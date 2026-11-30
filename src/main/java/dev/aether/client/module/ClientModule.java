package dev.aether.client.module;

public record ClientModule(String id, String name, String category, String description) {
    public ClientModule {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Module id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Module name is required");
        if (category == null || category.isBlank()) throw new IllegalArgumentException("Module category is required");
        if (description == null) description = "";
    }
}
