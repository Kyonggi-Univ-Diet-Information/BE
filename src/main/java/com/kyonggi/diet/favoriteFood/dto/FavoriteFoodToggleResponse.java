package com.kyonggi.diet.favoriteFood.dto;

public class FavoriteFoodToggleResponse {

    private final boolean favorited;

    public FavoriteFoodToggleResponse(boolean favorited) {
        this.favorited = favorited;
    }

    public boolean isFavorited() { return favorited; }
}
