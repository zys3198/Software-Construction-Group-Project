package com.campus.lowcarbon.model.entity;

import com.campus.lowcarbon.model.enums.ItemSort;

public class ItemSearchCriteria {
    private String keyword;
    private Long categoryId;
    private Double minPrice;
    private Double maxPrice;
    private ItemSort sort = ItemSort.LATEST;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Double getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(Double minPrice) {
        this.minPrice = minPrice;
    }

    public Double getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(Double maxPrice) {
        this.maxPrice = maxPrice;
    }

    public ItemSort getSort() {
        return sort;
    }

    public void setSort(ItemSort sort) {
        this.sort = sort == null ? ItemSort.LATEST : sort;
    }
}
