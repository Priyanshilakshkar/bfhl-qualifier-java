package com.bfhl.solution.model;

public class SubmitQueryRequest {
    private String finalQuery;

    public SubmitQueryRequest() {}

    public SubmitQueryRequest(String finalQuery) {
        this.finalQuery = finalQuery;
    }

    public String getFinalQuery() {
        return finalQuery;
    }

    public void setFinalQuery(String finalQuery) {
        this.finalQuery = finalQuery;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String finalQuery;

        public Builder finalQuery(String finalQuery) {
            this.finalQuery = finalQuery;
            return this;
        }

        public SubmitQueryRequest build() {
            return new SubmitQueryRequest(finalQuery);
        }
    }
}
