package com.example.authservice.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

//todo: try to pick response state from the bookmithra
public class ErrorResponse {
    private String error;
    private String timestamp;
    private Integer status;

    public ErrorResponse() {
    }

    public ErrorResponse(String error, Integer status) {
        this.error = error;
        this.status = status;
        this.timestamp = Instant.now().toString();
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
