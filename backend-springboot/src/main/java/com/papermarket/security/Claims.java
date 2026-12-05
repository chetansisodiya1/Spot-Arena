package com.papermarket.security;

public record Claims(String sub, String email, String name, String picture, boolean emailVerified) {
}
