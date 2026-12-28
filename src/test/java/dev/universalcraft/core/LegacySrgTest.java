package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LegacySrgTest {
    private static final LegacySrg.Old OLD = LegacySrg.srg(List.of(
            "CL: aa net/minecraft/block/Block",
            "CL: bb net/minecraft/util/EnumFacing",
            "CL: cc net/minecraft/block/material/Material",
            "FD: aa/a net/minecraft/block/Block/field_1_a",
            "MD: aa/b (Lbb;)V net/minecraft/block/Block/func_2_b (Lnet/minecraft/util/EnumFacing;)V",
            "MD: aa/c ()V net/minecraft/block/Block/func_3_c ()V",
            "FD: bb/a net/minecraft/util/EnumFacing/field_4_a",
            "MD: bb/b ()I net/minecraft/util/EnumFacing/func_5_b ()I"));

    private static final Names NOW = Names.tiny(List.of(
            "tiny\t2\t0\tofficial\tintermediary",
            "c\tx\tclass_1",
            "\tf\tI\tf\tfield_10",
            "\tm\t(Ly;)V\tg\tmethod_20",
            "c\ty\tclass_2",
            "\tf\tI\th\tfield_40",
            "\tm\t()I\ti\tmethod_50"));

    private static final Names CHAIN = LegacySrg.chain(OLD, List.of(new LegacySrg.Hop(List.of(
            "x net/minecraft/block/Block",
            "\tf field_1_a",
            "\tg (Ly;)V func_2_b",
            "y net/minecraft/util/Direction",
            "\th field_4_a",
            "\ti ()I func_5_b"), NOW)), Set.of("class_1", "class_2", "field_10", "method_20", "field_40", "method_50"));

    @Test
    void membersFollowTheirIds() {
        assertEquals("field_10", CHAIN.fields.get("net/minecraft/block/Block").get("field_1_a"));
        assertEquals("method_20", CHAIN.methods.get("net/minecraft/block/Block").get("func_2_b(Lnet/minecraft/util/EnumFacing;)V"));
        assertNull(CHAIN.methods.get("net/minecraft/block/Block").get("func_3_c()V"), "a removed member has no counterpart");
    }

    @Test
    void classesAreFoundByNameOrByWhereTheirMembersWent() {
        assertEquals("class_1", CHAIN.classes.get("net/minecraft/block/Block"));
        assertEquals("class_2", CHAIN.classes.get("net/minecraft/util/EnumFacing"), "renamed to Direction");
        assertNull(CHAIN.classes.get("net/minecraft/block/material/Material"));
    }
}
