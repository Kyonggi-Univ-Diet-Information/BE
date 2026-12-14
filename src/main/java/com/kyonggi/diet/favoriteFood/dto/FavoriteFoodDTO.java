package com.kyonggi.diet.favoriteFood.dto;

import com.kyonggi.diet.Food.eumer.Cuisine;
import com.kyonggi.diet.Food.eumer.FoodType;
import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.Food.eumer.SubRestaurant;

import java.time.LocalDateTime;

public class FavoriteFoodDTO {

    private Long foodId;
    private RestaurantType restaurantType;
    private SubRestaurant subRestaurant;
    private String name;
    private Long price;
    private Cuisine cuisine;
    private FoodType foodType;
    private LocalDateTime favoritedAt;

    public FavoriteFoodDTO(Long foodId, RestaurantType restaurantType, SubRestaurant subRestaurant,
                           String name, Long price, Cuisine cuisine, FoodType foodType, LocalDateTime favoritedAt) {
        this.foodId = foodId;
        this.restaurantType = restaurantType;
        this.subRestaurant = subRestaurant;
        this.name = name;
        this.price = price;
        this.cuisine = cuisine;
        this.foodType = foodType;
        this.favoritedAt = favoritedAt;
    }

    public Long getFoodId() { return foodId; }
    public RestaurantType getRestaurantType() { return restaurantType; }
    public SubRestaurant getSubRestaurant() { return subRestaurant; }
    public String getName() { return name; }
    public Long getPrice() { return price; }
    public Cuisine getCuisine() { return cuisine; }
    public FoodType getFoodType() { return foodType; }
    public LocalDateTime getFavoritedAt() { return favoritedAt; }
}
