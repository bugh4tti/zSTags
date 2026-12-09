package com.zs.tags;

import org.bukkit.Material;

import java.util.List;

public record Tag(String id, String name, String category, String display, Material material,
                  String permission, String obtain, List<String> lore) {
}
