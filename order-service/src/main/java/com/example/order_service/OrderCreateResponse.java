package com.example.order_service;

import com.fasterxml.jackson.annotation.JsonInclude;

public class OrderCreateResponse {
    private Long id;
    private Double total;
    private String status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String message;

    public OrderCreateResponse() {}

    public OrderCreateResponse(Long id, Double total, String status, String message) {
        this.id = id;
        this.total = total;
        this.status = status;
        this.message = message;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Double getTotal() { return total; }
    public void setTotal(Double total) { this.total = total; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}