package com.lifelink.dto;

/**
 * Marker for response records that expose an entity id, used by the audit aspect.
 */
public interface Identifiable {
    Long id();
}
