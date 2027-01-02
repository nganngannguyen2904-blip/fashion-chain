package com.fashionchain.entity.enums;

public enum ProductStyle {
    OFFICE("Công sở", "Sơ mi, vest, quần âu và đầm mặc đi làm, đi họp."),
    ACTIVE("Năng động", "Áo thun, hoodie, jeans và quần túi hộp cho ngày đi học, đi chơi."),
    DRESS("Váy và đầm dài", "Đầm maxi, đầm midi và chân váy, phần lớn dài qua gối."),
    BASIC("Cơ bản và phụ kiện", "Áo trơn dễ phối, đồ mặc nhà, túi và khăn.");

    private final String label;
    private final String description;
    ProductStyle(String label, String description) { this.label = label; this.description = description; }
    public String getLabel() { return label; }
    public String getDescription() { return description; }
}
