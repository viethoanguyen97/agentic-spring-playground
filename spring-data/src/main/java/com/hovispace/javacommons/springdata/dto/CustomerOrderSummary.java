package com.hovispace.javacommons.springdata.dto;

import java.math.BigDecimal;

public record CustomerOrderSummary(String customerName, int orderCount, BigDecimal totalAmount) {}
