package com.relay.engine;

public class LeaseLostException extends RuntimeException {
    public LeaseLostException(long jobId) {
        super("Lease lost for job " + jobId);
    }
}