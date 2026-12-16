package com.extend.smart_inventory_cold_chain.viewmodel;

/**
 * Typed one-shot action state for ViewModel -> View feedback (loading, success, error).
 */
public final class ActionResult {
    public enum Status { IDLE, LOADING, SUCCESS, ERROR }

    private final Status status;
    private final String message;
    private boolean handled;

    private ActionResult(Status status, String message) {
        this.status = status;
        this.message = message;
    }

    public static ActionResult idle() { return new ActionResult(Status.IDLE, null); }
    public static ActionResult loading() { return new ActionResult(Status.LOADING, null); }
    public static ActionResult success(String message) { return new ActionResult(Status.SUCCESS, message); }
    public static ActionResult error(String message) { return new ActionResult(Status.ERROR, message); }

    public Status getStatus() { return status; }
    public String getMessage() { return message; }

    public boolean consumeIfUnhandled() {
        if (handled) return false;
        handled = true;
        return true;
    }
}
