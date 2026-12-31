package com.lookerservice.platform.errors.internal.web;

/** One field that failed validation. */
record FieldProblem(String field, String message) {
}
