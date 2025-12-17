/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;


import org.junit.jupiter.api.BeforeEach; // FIX: Correct annotation for setup before each test
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
// FIX: Removed unused and incorrect imports for clarity


/**
 * Tests for the utility methods in the Tag record.
 */
public class TestTag
  {
  private Tag root, tag2, tag3, tag4;
  private int imageId = 0;
  // FIX: Replaced @BeforeAll with @BeforeEach.
  // This ensures this method runs before every @Test, creating fresh test data each time.
  @BeforeEach
  public void makeTagSetUp() {
    root = new Tag(1, 0, "TagA");
    tag2 = new Tag(2, 1, "TagB");
    tag3 = new Tag(3, 2, "TagC");  // TagA/TagB/TagC
    tag4 = new Tag(4, 1, "TagD");  // TagA/TagD
  }

  @Test
  public void testMakeTagSet()
    { // Because setUp() runs before this, tag1 and tag2 are guaranteed to be initialized.
      TagSet tagSet = new TagSet(root, tag2);
      assertTrue(tagSet.contains(root));
      assertTrue(tagSet.contains(tag2));
      assertFalse(tagSet.contains(tag3));
    }



  @Test
  public void testIntersection_noOverlap()
    { TagSet tagSetA = new TagSet(root, tag2);
      TagSet tagSetB = new TagSet(tag3, tag4);
      tagSetA.intersect(tagSetB);
      assertEquals(0,tagSetA.size());
      assertEquals(2,tagSetB.size());
    }

  @Test
  public void testIntersection_withIdenticalSets()
    { TagSet tagSetA = new TagSet(root, tag2, tag3);
      TagSet tagSetB = new TagSet(root, tag2, tag3);
      tagSetA.intersect(tagSetB);
      assertEquals(3,tagSetA.size());
    }

    @Test
    public void testIntersection_withOverlap()
      {
        TagSet tagSetA = new TagSet(root, tag2, tag3);
        TagSet tagSetB = new TagSet(tag2, tag3, tag4);
        tagSetA.intersect(tagSetB);
        assertEquals(2,tagSetA.size());
        assertTrue(tagSetA.toString().contains(tag2.toString()));
        assertTrue(tagSetA.toString().contains(tag3.toString()));
        assertFalse(tagSetA.toString().contains(tag4.toString()));
        assertFalse(tagSetA.toString().contains(root.toString()));
      }
    @Test
    public void testIntersection_withEmptySet()
      { TagSet tagSetA = new TagSet(root, tag2, tag3);
        TagSet tagSetB = new TagSet();
        TagSet tagSetC = new TagSet(root, tag2, tag3);
        tagSetA.intersect(tagSetB);
        assertFalse(tagSetA.contains(root));
        assertFalse(tagSetA.contains(tag2));
        assertFalse(tagSetA.contains(tag3));
        assertEquals(0,tagSetA.size());
        assertEquals(0,tagSetB.size());
        tagSetB.intersect(tagSetC);
        assertEquals(0,tagSetB.size());
        assertEquals(3,tagSetC.size());

      }


  @Test
  public void testUnion_withOverlap()
    { TagSet tagSetA = new TagSet(root, tag2, tag3);
      TagSet tagSetB = new TagSet(tag2, tag3, tag4);

      assertEquals(3,tagSetA.size());
      tagSetA.union(tagSetB);
      assertEquals(4,tagSetA.size());
      assertTrue(tagSetA.contains(root));
      assertTrue(tagSetA.contains(tag2));
      assertTrue(tagSetA.contains(tag3));
      assertTrue(tagSetA.contains(tag4));
      assertTrue(tagSetA.toString().contains(root.toString()));
      assertTrue(tagSetA.toString().contains(tag2.toString()));
      assertTrue(tagSetA.toString().contains(tag4.toString()));
    }

  @Test
  public void testUnion_noOverlap()
    { TagSet tagSetA = new TagSet(root, tag2);
      TagSet tagSetB = new TagSet(tag3, tag4);
      tagSetA.union(tagSetB);
      assertEquals(4,tagSetA.size());
      assertTrue(tagSetA.contains(root));
      assertTrue(tagSetA.contains(tag2));
      assertTrue(tagSetA.contains(tag3));
      assertTrue(tagSetA.contains(tag4));

      assertTrue(tagSetA.toString().contains(tag4.toString()));
      assertTrue(tagSetA.toString().contains(root.toString()));
      assertTrue(tagSetA.toString().contains(tag2.toString()));
      assertTrue(tagSetA.toString().contains(tag3.toString()));


    }



}
