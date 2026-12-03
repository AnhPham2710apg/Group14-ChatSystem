package com.group14.server.models;

/** Committed result relative to the actor; internal peer routing is not serialized wholesale. */
public record FriendshipChange(int peerUserId, Integer friendshipId, String relationship, boolean changed) {}
