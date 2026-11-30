package dev.aether.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AetherSocialServer {
    private static final Gson GSON = new Gson();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final int ITERATIONS = 210_000;
    private static final int TOKEN_TTL_SECONDS = 60 * 60 * 24 * 14;
    private static Connection db;

    private record Session(String username, long expiresAt) {}

    public static void main(String[] args) throws Exception {
        String host = System.getenv().getOrDefault("AETHER_HOST", "127.0.0.1");
        int port = Integer.parseInt(System.getenv().getOrDefault("AETHER_PORT", "8765"));
        Path data = Path.of(System.getenv().getOrDefault("AETHER_DATA_DIR", "./data"));
        Files.createDirectories(data);
        db = DriverManager.getConnection("jdbc:sqlite:" + data.resolve("aether-social.sqlite"));
        initializeDatabase();

        HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 64);
        server.createContext("/health", exchange -> send(exchange, 200, obj("status", "ok")));
        server.createContext("/api/", AetherSocialServer::handle);
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(
                Math.max(4, Runtime.getRuntime().availableProcessors())));
        server.start();
        System.out.println("Aether Social Server listening on http://" + host + ":" + port);
    }

    private static synchronized void initializeDatabase() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.executeUpdate("PRAGMA journal_mode=WAL");
            s.executeUpdate("PRAGMA foreign_keys=ON");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS users (username TEXT PRIMARY KEY COLLATE NOCASE, salt TEXT NOT NULL, password_hash TEXT NOT NULL, created_at INTEGER NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS friendships (requester TEXT NOT NULL COLLATE NOCASE, addressee TEXT NOT NULL COLLATE NOCASE, status TEXT NOT NULL, created_at INTEGER NOT NULL, PRIMARY KEY(requester, addressee), FOREIGN KEY(requester) REFERENCES users(username), FOREIGN KEY(addressee) REFERENCES users(username))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS presence (username TEXT PRIMARY KEY COLLATE NOCASE, server_name TEXT NOT NULL DEFAULT '', visible INTEGER NOT NULL DEFAULT 1, last_seen INTEGER NOT NULL, FOREIGN KEY(username) REFERENCES users(username))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS messages (id INTEGER PRIMARY KEY AUTOINCREMENT, sender TEXT NOT NULL COLLATE NOCASE, recipient TEXT NOT NULL COLLATE NOCASE, body TEXT NOT NULL, created_at INTEGER NOT NULL, FOREIGN KEY(sender) REFERENCES users(username), FOREIGN KEY(recipient) REFERENCES users(username))");
            s.executeUpdate("CREATE INDEX IF NOT EXISTS messages_pair ON messages(sender, recipient, id)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS waypoints (id TEXT PRIMARY KEY, owner TEXT NOT NULL COLLATE NOCASE, label TEXT NOT NULL, dimension TEXT NOT NULL, x INTEGER NOT NULL, y INTEGER NOT NULL, z INTEGER NOT NULL, created_at INTEGER NOT NULL, FOREIGN KEY(owner) REFERENCES users(username))");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS waypoint_shares (waypoint_id TEXT NOT NULL, recipient TEXT NOT NULL COLLATE NOCASE, created_at INTEGER NOT NULL, PRIMARY KEY(waypoint_id, recipient), FOREIGN KEY(waypoint_id) REFERENCES waypoints(id) ON DELETE CASCADE, FOREIGN KEY(recipient) REFERENCES users(username))");
        }
    }

    private static synchronized void handle(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String path = ex.getRequestURI().getPath().substring("/api".length());
            JsonObject body = method.equals("GET") || method.equals("DELETE") ? new JsonObject() : readBody(ex);
            if (method.equals("POST") && path.equals("/register")) { register(ex, body); return; }
            if (method.equals("POST") && path.equals("/login")) { login(ex, body); return; }
            if (method.equals("POST") && path.equals("/logout")) { logout(ex); return; }

            String user = authenticated(ex);
            if (user == null) { send(ex, 401, error("Authentication required")); return; }

            if (method.equals("POST") && path.equals("/presence")) { updatePresence(ex, user, body); return; }
            if (method.equals("GET") && path.equals("/friends")) { listFriends(ex, user); return; }
            if (method.equals("POST") && path.equals("/friends/request")) { requestFriend(ex, user, body); return; }
            if (method.equals("POST") && path.equals("/friends/accept")) { acceptFriend(ex, user, body); return; }
            if (method.equals("DELETE") && path.startsWith("/friends/")) { removeFriend(ex, user, decode(path.substring(9))); return; }
            if (method.equals("GET") && path.equals("/messages")) { listMessages(ex, user); return; }
            if (method.equals("POST") && path.equals("/messages")) { sendMessage(ex, user, body); return; }
            if (method.equals("GET") && path.equals("/waypoints")) { listWaypoints(ex, user); return; }
            if (method.equals("POST") && path.equals("/waypoints")) { addWaypoint(ex, user, body); return; }
            if (method.equals("POST") && path.equals("/waypoints/share")) { shareWaypoint(ex, user, body); return; }
            if (method.equals("DELETE") && path.startsWith("/waypoints/")) { deleteWaypoint(ex, user, path.substring(11)); return; }
            send(ex, 404, error("Endpoint not found"));
        } catch (IllegalArgumentException e) {
            send(ex, 400, error(e.getMessage()));
        } catch (SQLException e) {
            e.printStackTrace();
            send(ex, 500, error("Database operation failed"));
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, error("Internal server error"));
        }
    }

    private static void register(HttpExchange ex, JsonObject b) throws Exception {
        String name = required(b, "username").trim();
        String password = required(b, "password");
        if (!name.matches("[A-Za-z0-9_]{3,16}")) throw new IllegalArgumentException("Username must be 3-16 letters, digits or underscores");
        if (password.length() < 10 || password.length() > 128) throw new IllegalArgumentException("Password must be 10-128 characters");
        byte[] salt = new byte[16]; RANDOM.nextBytes(salt);
        try (PreparedStatement p = db.prepareStatement("INSERT INTO users(username,salt,password_hash,created_at) VALUES(?,?,?,?)")) {
            p.setString(1, name); p.setString(2, Base64.getEncoder().encodeToString(salt));
            p.setString(3, hash(password.toCharArray(), salt)); p.setLong(4, Instant.now().getEpochSecond()); p.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                send(ex, 409, error("Username already exists")); return;
            }
            throw e;
        }
        issueSession(ex, name);
    }

    private static void login(HttpExchange ex, JsonObject b) throws Exception {
        String name = required(b, "username").trim();
        String password = required(b, "password");
        try (PreparedStatement p = db.prepareStatement("SELECT salt,password_hash FROM users WHERE username=?")) {
            p.setString(1, name);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) { send(ex, 401, error("Invalid username or password")); return; }
                byte[] salt = Base64.getDecoder().decode(r.getString(1));
                byte[] actual = Base64.getDecoder().decode(hash(password.toCharArray(), salt));
                byte[] expected = Base64.getDecoder().decode(r.getString(2));
                if (!MessageDigest.isEqual(actual, expected)) { send(ex, 401, error("Invalid username or password")); return; }
            }
        }
        issueSession(ex, name);
    }

    private static String hash(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try { return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded()); }
        finally { spec.clearPassword(); java.util.Arrays.fill(password, '\0'); }
    }


    private static void logout(HttpExchange ex) throws SQLException, IOException {
        String header = ex.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            send(ex, 401, error("Authentication required"));
            return;
        }
        String token = header.substring(7);
        Session session = SESSIONS.remove(token);
        if (session == null) {
            send(ex, 401, error("Session is not active"));
            return;
        }
        try (PreparedStatement p = db.prepareStatement("UPDATE presence SET server_name='', visible=0, last_seen=0 WHERE username=?")) {
            p.setString(1, session.username());
            p.executeUpdate();
        }
        send(ex, 200, obj("ok", true));
    }

    private static void issueSession(HttpExchange ex, String username) throws IOException {
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SESSIONS.put(token, new Session(username, Instant.now().getEpochSecond() + TOKEN_TTL_SECONDS));
        JsonObject out = obj("token", token); out.addProperty("username", username);
        out.addProperty("expiresIn", TOKEN_TTL_SECONDS); send(ex, 200, out);
    }

    private static String authenticated(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith("Bearer ")) return null;
        String token = header.substring(7);
        Session session = SESSIONS.get(token);
        if (session == null) return null;
        if (session.expiresAt() < Instant.now().getEpochSecond()) { SESSIONS.remove(token); return null; }
        return session.username();
    }

    private static void updatePresence(HttpExchange ex, String user, JsonObject b) throws SQLException, IOException {
        String server = optional(b, "server", "");
        if (server.length() > 128) throw new IllegalArgumentException("Server label is too long");
        boolean visible = !b.has("visible") || b.get("visible").getAsBoolean();
        try (PreparedStatement p = db.prepareStatement("INSERT INTO presence(username,server_name,visible,last_seen) VALUES(?,?,?,?) ON CONFLICT(username) DO UPDATE SET server_name=excluded.server_name,visible=excluded.visible,last_seen=excluded.last_seen")) {
            p.setString(1,user); p.setString(2,server); p.setInt(3,visible?1:0); p.setLong(4,Instant.now().getEpochSecond()); p.executeUpdate();
        }
        send(ex, 200, obj("ok", true));
    }

    private static void listFriends(HttpExchange ex, String user) throws SQLException, IOException {
        JsonObject out = obj("username", user);
        var arr = new com.google.gson.JsonArray();
        String sql = "SELECT u.username, f.status, p.server_name, p.visible, p.last_seen, f.requester, f.addressee FROM friendships f JOIN users u ON u.username=CASE WHEN f.requester=? THEN f.addressee ELSE f.requester END LEFT JOIN presence p ON p.username=u.username WHERE f.requester=? OR f.addressee=? ORDER BY u.username";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setString(1,user); p.setString(2,user); p.setString(3,user);
            try (ResultSet r=p.executeQuery()) {
                while(r.next()) {
                    JsonObject friend=obj("username",r.getString(1),"status",r.getString(2));
                    long seen=r.getLong(5);
                    boolean accepted = r.getString(2).equalsIgnoreCase("ACCEPTED");
                    boolean online = accepted && seen>0 && Instant.now().getEpochSecond()-seen<90;
                    friend.addProperty("online",online);
                    friend.addProperty("server",online && r.getInt(4)==1 ? r.getString(3) : "");
                    friend.addProperty("lastSeen",seen);
                    friend.addProperty("direction", r.getString(7).equalsIgnoreCase(user) ? "OUTGOING" : "INCOMING");
                    arr.add(friend);
                }
            }
        }
        out.add("friends",arr); send(ex,200,out);
    }

    private static void requestFriend(HttpExchange ex, String user, JsonObject b) throws SQLException, IOException {
        String target=required(b,"username").trim();
        if(target.equalsIgnoreCase(user)) throw new IllegalArgumentException("You cannot add yourself");
        if(!existsUser(target)) { send(ex,404,error("User not found")); return; }
        try(PreparedStatement reverse=db.prepareStatement("UPDATE friendships SET status='ACCEPTED' WHERE requester=? AND addressee=? AND status='PENDING'")) {
            reverse.setString(1,target); reverse.setString(2,user);
            if(reverse.executeUpdate()>0) { send(ex,200,obj("ok",true,"status","ACCEPTED")); return; }
        }
        if(areFriends(user,target)) { send(ex,409,error("You are already friends")); return; }
        try(PreparedStatement p=db.prepareStatement("INSERT INTO friendships(requester,addressee,status,created_at) VALUES(?,?,'PENDING',?)")) {
            p.setString(1,user);p.setString(2,target);p.setLong(3,Instant.now().getEpochSecond());p.executeUpdate();
        } catch(SQLException e) {
            send(ex,409,error("A friend request already exists")); return;
        }
        send(ex,200,obj("ok",true,"status","PENDING"));
    }

    private static void acceptFriend(HttpExchange ex,String user,JsonObject b) throws SQLException,IOException {
        String requester=required(b,"username").trim();
        try(PreparedStatement p=db.prepareStatement("UPDATE friendships SET status='ACCEPTED' WHERE requester=? AND addressee=? AND status='PENDING'")) {
            p.setString(1,requester);p.setString(2,user);
            if(p.executeUpdate()==0){send(ex,404,error("Pending request not found"));return;}
        }
        send(ex,200,obj("ok",true));
    }

    private static void removeFriend(HttpExchange ex,String user,String other) throws SQLException,IOException {
        try(PreparedStatement shares=db.prepareStatement("DELETE FROM waypoint_shares WHERE (recipient=? AND waypoint_id IN (SELECT id FROM waypoints WHERE owner=?)) OR (recipient=? AND waypoint_id IN (SELECT id FROM waypoints WHERE owner=?))")) {
            shares.setString(1,other); shares.setString(2,user); shares.setString(3,user); shares.setString(4,other); shares.executeUpdate();
        }
        try(PreparedStatement p=db.prepareStatement("DELETE FROM friendships WHERE (requester=? AND addressee=?) OR (requester=? AND addressee=?)")) {
            p.setString(1,user);p.setString(2,other);p.setString(3,other);p.setString(4,user);p.executeUpdate();
        }
        send(ex,200,obj("ok",true));
    }

    private static void sendMessage(HttpExchange ex,String user,JsonObject b) throws SQLException,IOException {
        String to=required(b,"to").trim(), body=required(b,"message").trim();
        if(body.isEmpty()||body.length()>2000) throw new IllegalArgumentException("Message must be 1-2000 characters");
        if(!areFriends(user,to)){send(ex,403,error("Private messages are only available between accepted friends"));return;}
        try(PreparedStatement p=db.prepareStatement("INSERT INTO messages(sender,recipient,body,created_at) VALUES(?,?,?,?)")) {
            p.setString(1,user);p.setString(2,to);p.setString(3,body);p.setLong(4,Instant.now().getEpochSecond());p.executeUpdate();
        }
        send(ex,200,obj("ok",true));
    }

    private static void listMessages(HttpExchange ex,String user) throws SQLException,IOException {
        String with=query(ex,"with");
        if(with==null||with.isBlank()) throw new IllegalArgumentException("Missing 'with' username");
        if(!areFriends(user,with)){send(ex,403,error("Messages are only available between accepted friends"));return;}
        var arr=new com.google.gson.JsonArray();
        try(PreparedStatement p=db.prepareStatement("SELECT id,sender,recipient,body,created_at FROM messages WHERE (sender=? AND recipient=?) OR (sender=? AND recipient=?) ORDER BY id DESC LIMIT 100")) {
            p.setString(1,user);p.setString(2,with);p.setString(3,with);p.setString(4,user);
            try(ResultSet r=p.executeQuery()){while(r.next()){JsonObject m=new JsonObject();m.addProperty("id",r.getLong(1));m.addProperty("from",r.getString(2));m.addProperty("to",r.getString(3));m.addProperty("message",r.getString(4));m.addProperty("createdAt",r.getLong(5));arr.add(m);}}
        }
        JsonObject out=new JsonObject();out.add("messages",arr);send(ex,200,out);
    }

    private static void addWaypoint(HttpExchange ex,String user,JsonObject b) throws SQLException,IOException {
        String label=required(b,"label").trim(), dimension=required(b,"dimension").trim();
        int x=b.get("x").getAsInt(), y=b.get("y").getAsInt(), z=b.get("z").getAsInt();
        if(label.isEmpty()||label.length()>48||dimension.length()>128) throw new IllegalArgumentException("Invalid waypoint label or dimension");
        String id=UUID.randomUUID().toString();
        try(PreparedStatement p=db.prepareStatement("INSERT INTO waypoints(id,owner,label,dimension,x,y,z,created_at) VALUES(?,?,?,?,?,?,?,?)")) {
            p.setString(1,id);p.setString(2,user);p.setString(3,label);p.setString(4,dimension);p.setInt(5,x);p.setInt(6,y);p.setInt(7,z);p.setLong(8,Instant.now().getEpochSecond());p.executeUpdate();
        }
        send(ex,200,obj("ok",true,"id",id));
    }

    private static void listWaypoints(HttpExchange ex,String user) throws SQLException,IOException {
        var arr=new com.google.gson.JsonArray();
        String sql = "SELECT w.id,w.owner,w.label,w.dimension,w.x,w.y,w.z,w.created_at FROM waypoints w WHERE w.owner=? OR EXISTS (SELECT 1 FROM waypoint_shares s WHERE s.waypoint_id=w.id AND s.recipient=?) ORDER BY w.created_at DESC";
        try(PreparedStatement p=db.prepareStatement(sql)) {
            p.setString(1,user); p.setString(2,user);
            try(ResultSet r=p.executeQuery()){while(r.next()){JsonObject w=new JsonObject();w.addProperty("id",r.getString(1));w.addProperty("owner",r.getString(2));w.addProperty("label",r.getString(3));w.addProperty("dimension",r.getString(4));w.addProperty("x",r.getInt(5));w.addProperty("y",r.getInt(6));w.addProperty("z",r.getInt(7));w.addProperty("createdAt",r.getLong(8));w.addProperty("shared",!r.getString(2).equalsIgnoreCase(user));arr.add(w);}}
        }
        JsonObject out=new JsonObject();out.add("waypoints",arr);send(ex,200,out);
    }


    private static void shareWaypoint(HttpExchange ex,String user,JsonObject b) throws SQLException,IOException {
        String id=required(b,"id"), recipient=required(b,"to").trim();
        if(!areFriends(user,recipient)){send(ex,403,error("Waypoints can only be shared with accepted friends"));return;}
        try(PreparedStatement check=db.prepareStatement("SELECT 1 FROM waypoints WHERE id=? AND owner=?")) {
            check.setString(1,id);check.setString(2,user);
            try(ResultSet r=check.executeQuery()){if(!r.next()){send(ex,404,error("Waypoint not found or not owned by you"));return;}}
        }
        try(PreparedStatement p=db.prepareStatement("INSERT INTO waypoint_shares(waypoint_id,recipient,created_at) VALUES(?,?,?)")) {
            p.setString(1,id);p.setString(2,recipient);p.setLong(3,Instant.now().getEpochSecond());p.executeUpdate();
        } catch(SQLException duplicate) {
            send(ex,409,error("Waypoint is already shared with this friend"));return;
        }
        send(ex,200,obj("ok",true));
    }

    private static void deleteWaypoint(HttpExchange ex,String user,String id) throws SQLException,IOException {
        try(PreparedStatement p=db.prepareStatement("DELETE FROM waypoints WHERE id=? AND owner=?")){p.setString(1,id);p.setString(2,user);p.executeUpdate();}
        send(ex,200,obj("ok",true));
    }

    private static boolean existsUser(String name) throws SQLException {
        try(PreparedStatement p=db.prepareStatement("SELECT 1 FROM users WHERE username=?")){p.setString(1,name);try(ResultSet r=p.executeQuery()){return r.next();}}
    }
    private static boolean areFriends(String a,String b) throws SQLException {
        try(PreparedStatement p=db.prepareStatement("SELECT 1 FROM friendships WHERE status='ACCEPTED' AND ((requester=? AND addressee=?) OR (requester=? AND addressee=?))")){p.setString(1,a);p.setString(2,b);p.setString(3,b);p.setString(4,a);try(ResultSet r=p.executeQuery()){return r.next();}}
    }
    private static JsonObject readBody(HttpExchange ex) throws IOException {
        byte[] bytes=ex.getRequestBody().readNBytes(65537);
        if(bytes.length>65536) throw new IllegalArgumentException("Request body too large");
        if(bytes.length==0) return new JsonObject();
        return JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
    }
    private static String required(JsonObject o,String key) {
        if(!o.has(key)||o.get(key).isJsonNull()) throw new IllegalArgumentException("Missing field: "+key);
        String value=o.get(key).getAsString();
        if(value.length()>2048) throw new IllegalArgumentException("Field too long: "+key);
        return value;
    }
    private static String optional(JsonObject o,String key,String fallback){return o.has(key)&&!o.get(key).isJsonNull()?o.get(key).getAsString():fallback;}
    private static String query(HttpExchange ex,String key) {
        String q=ex.getRequestURI().getRawQuery();if(q==null)return null;
        for(String part:q.split("&")){String[] kv=part.split("=",2);if(decode(kv[0]).equals(key))return kv.length>1?decode(kv[1]):"";}return null;
    }
    private static String decode(String s){return URLDecoder.decode(s,StandardCharsets.UTF_8);}
    private static JsonObject obj(Object... pairs) {
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            String key = String.valueOf(pairs[i]);
            Object value = pairs[i + 1];
            if (value instanceof Boolean b) o.addProperty(key, b);
            else if (value instanceof Number n) o.addProperty(key, n);
            else if (value == null) o.add(key, com.google.gson.JsonNull.INSTANCE);
            else o.addProperty(key, String.valueOf(value));
        }
        return o;
    }
    private static JsonObject error(String message){return obj("error",message);}
    private static void send(HttpExchange ex,int status,JsonObject body)throws IOException{
        byte[] bytes=GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control","no-store");
        ex.getResponseHeaders().set("X-Content-Type-Options","nosniff");
        ex.sendResponseHeaders(status,bytes.length);
        try(var out=ex.getResponseBody()){out.write(bytes);}
    }
}
