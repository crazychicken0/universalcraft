package dev.universalcraft.api;

/**
 * One block a placement changed: what was there before, what is there now (the same as before when the event fires
 * ahead of the change), and the update flags it was set with.
 *
 * @param pos      where
 * @param replaced what was there
 * @param placed   what is there
 * @param flags    the game's update flags
 */
public record UPlacedBlock(UPos pos, UBlockState replaced, UBlockState placed, int flags) { }