package com.gmail.nossr50.skills;

/**
 * The kind of tool a block was broken with, as far as the gathering rule cares ({@link BlockBreakXp#branch}). Kept
 * MC-free: the listener classifies the held stack ({@code platform.ItemUtils#gatherTool}), the rule reads only this.
 */
public enum GatherTool {
    PICKAXE,
    HOE,
    AXE,
    SHOVEL,
    /** A bare hand, a sword, a stick, a block: anything that is none of the four above. */
    OTHER
}
