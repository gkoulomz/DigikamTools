package com.koulomzin.libdigikamtools;


import org.junit.jupiter.api.BeforeEach; // FIX: Correct annotation for setup before each test
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
// FIX: Removed unused and incorrect imports for clarity


/**
 * Tests for the utility methods in the Tag record.
 */
public class TagTest {

  private Tag tag1, tag2, tag3, tag4;

  // FIX: Replaced @BeforeAll with @BeforeEach.
  // This ensures this method runs before every @Test, creating fresh test data each time.
  @BeforeEach
  public void setUp() {
    tag1 = new Tag(1, 0, "TagA");
    tag2 = new Tag(2, 0, "TagB");
    tag3 = new Tag(3, 1, "TagC");
    tag4 = new Tag(4, 1, "TagD");
  }

  @Test
  public void testSet() {
    // Because setUp() runs before this, tag1 and tag2 are guaranteed to be initialized.
    HashSet<Tag> set = Tag.set(tag1, tag2);
    assertEquals(2, set.size());
    assertTrue(set.contains(tag1));
    assertTrue(set.contains(tag2));
  }

  @Test
  public void testAdd() {
    HashSet<Tag> set = Tag.set(tag1);
    Tag.add(set, tag2, tag3);
    assertEquals(3, set.size());
    assertTrue(set.contains(tag1));
    assertTrue(set.contains(tag2));
    assertTrue(set.contains(tag3));
  }

  @Test
  public void testIntersection_withOverlap() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2, tag3);
    HashSet<Tag> set2 = Tag.set(tag2, tag3, tag4);
    HashSet<Tag> intersection = Tag.intersection(set1, set2);
    assertEquals(2, intersection.size());
    assertTrue(intersection.contains(tag2));
    assertTrue(intersection.contains(tag3));
  }

  @Test
  public void testIntersection_noOverlap() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2);
    HashSet<Tag> set2 = Tag.set(tag3, tag4);
    HashSet<Tag> intersection = Tag.intersection(set1, set2);
    assertTrue(intersection.isEmpty());
  }

  @Test
  public void testIntersection_withIdenticalSets() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2);
    HashSet<Tag> set2 = Tag.set(tag1, tag2);
    HashSet<Tag> intersection = Tag.intersection(set1, set2);
    assertEquals(2, intersection.size());
    assertEquals(set1, intersection);
  }

  @Test
  public void testUnion_withOverlap() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2);
    HashSet<Tag> set2 = Tag.set(tag2, tag3);
    HashSet<Tag> union = Tag.union(set1, set2);
    assertEquals(3, union.size());
    assertTrue(union.contains(tag1));
    assertTrue(union.contains(tag2));
    assertTrue(union.contains(tag3));
  }

  @Test
  public void testUnion_noOverlap() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2);
    HashSet<Tag> set2 = Tag.set(tag3, tag4);
    HashSet<Tag> union = Tag.union(set1, set2);
    assertEquals(4, union.size());
  }

  @Test
  public void testDifference_withOverlap() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2, tag3);
    HashSet<Tag> set2 = Tag.set(tag2, tag3, tag4);
    HashSet<Tag> difference = Tag.difference(set1, set2);
    assertEquals(1, difference.size());
    assertTrue(difference.contains(tag1));
  }

  @Test
  public void testDifference_noOverlap() {
    HashSet<Tag> set1 = Tag.set(tag1, tag2);
    HashSet<Tag> set2 = Tag.set(tag3, tag4);
    HashSet<Tag> difference = Tag.difference(set1, set2);
    assertEquals(2, difference.size());
    assertEquals(set1, difference);
  }

  @Test
  public void testIntersection_withVarArgs() {
    HashSet<Tag> set = Tag.set(tag1, tag2, tag3);
    HashSet<Tag> intersection = Tag.intersection(set, tag2, tag4);
    assertEquals(1, intersection.size());
    assertTrue(intersection.contains(tag2));
  }

  @Test
  public void testUnion_withVarArgs() {
    HashSet<Tag> set = Tag.set(tag1, tag2);
    HashSet<Tag> union = Tag.union(set, tag3, tag4);
    assertEquals(4, union.size());
    assertTrue(union.contains(tag3));
    assertTrue(union.contains(tag4));
  }
}
