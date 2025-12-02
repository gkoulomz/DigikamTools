package com.koulomzin.libdigikamtools;


import org.junit.jupiter.api.BeforeEach; // FIX: Correct annotation for setup before each test
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
// FIX: Removed unused and incorrect imports for clarity


/**
 * Tests for the utility methods in the Tag record.
 */
public class TestTag
  {
  private Tag root, tag2, tag3, tag4;

  // FIX: Replaced @BeforeAll with @BeforeEach.
  // This ensures this method runs before every @Test, creating fresh test data each time.
  @BeforeEach
  public void makeTagSetUp() {
    root = new Tag(1, 0, "TagA");
    tag2 = new Tag(2, 1, "TagB");
    tag3 = new Tag(3, 2, "TagC");  // TagA/TagB/TagC
    tag4 = new Tag(4, 1, "TagD");  // TagA/TagD
  }

  public TagPath pathMaker(String...  names)
    { Tag[] tagArray = new Tag[names.length];
      int i = 0;
      int pid = 0;
      for (String name : names)
        { i++;
          tagArray[i] = new Tag(i, pid, name);
          pid = i;
        }
      return new TagPath(tagArray);
    }


  @Test
  public void testMakeTagSet()
    { // Because setUp() runs before this, tag1 and tag2 are guaranteed to be initialized.
      TagPath tp = new TagPath(root, tag2);
      assertTrue(tp.toString().contains(root.name()));
      assertTrue(tp.path.contains(tag2.name()));
    }


  @Test
  public void testIntersection_noOverlap()
    { TagPath tpR23 = new TagPath(root, tag2, tag3);
      TagPath tpR34 = new TagPath(root, tag3, tag4);
      TagPath tpR24 = new TagPath(root, tag2, tag4);
      TagPathSet tpsR23_R34 = new TagPathSet(tpR23,tpR24);
      //TagPathSet tps123_134 = new TagPathSet();
      TagPathSet tps134 = new TagPathSet(tpR34);
      tps134.intersect(tpsR23_R34);
      assertEquals(0,tps134.size());
    }

  @Test
  public void testIntersection_withIdenticalSets()
    { TagPath tpR23 = new TagPath(root, tag2, tag3);
      TagPath tp234 = new TagPath(tag2, tag3, tag4);
      TagPath tpR34 = new TagPath(root, tag3, tag4);
      TagPathSet tps123_234 = new TagPathSet(tpR23,tp234);
      tps123_234.intersect(tps123_234);
      assertEquals(2,tps123_234.size());

    }

  @Test
  public void testUnion_withOverlap()
    { TagPath tpR23 = new TagPath(root, tag2, tag3);
      TagPath tp234 = new TagPath(tag2, tag3, tag4);
      TagPath tpR34 = new TagPath(root, tag3, tag4);
      TagPathSet tps123_234 = new TagPathSet(tpR23,tp234);
      TagPathSet tps123_134 = new TagPathSet(tpR23,tpR34);
      TagPathSet tps234_134 = new TagPathSet(tp234,tpR34);
      TagPathSet x = new TagPathSet();
      assertEquals(0, x.size());
      x.union(tps123_134);
      assertEquals(2,x.size());
      assertTrue(x.toString().contains(tpR23.toString()));
      assertTrue(x.toString().contains(tpR34.toString()));
    }

  @Test
  public void testUnion_noOverlap()
    { TagPath tpR23 = new TagPath(root, tag2, tag3);
      TagPath tp234 = new TagPath(tag2, tag3, tag4);
      TagPath tpR34 = new TagPath(root, tag3, tag4);
      TagPathSet tps123_234 = new TagPathSet(tpR23,tp234);
      TagPathSet tps134 = new TagPathSet(tpR34);
      tps134.union(tps123_234);
      assertEquals(3,tps134.size());
      assertTrue(tps134.toString().contains(tpR23.toString()));
      assertTrue(tps134.toString().contains(tpR34.toString()));
      assertTrue(tps134.toString().contains(tp234.toString()));
    }

  @Test
  public void testIntersection_withOverlap()
    {
      TagPath tpR23 = new TagPath(root, tag2, tag3);
      TagPath tp234 = new TagPath(tag2, tag3, tag4);
      TagPath tpR34 = new TagPath(root, tag3, tag4);
      TagPathSet tps123_234 = new TagPathSet(tpR23,tp234);
      TagPathSet tps123_134 = new TagPathSet(tpR23,tpR34);
      TagPathSet tps234_134 = new TagPathSet(tp234,tpR34);
      TagPathSet x = new TagPathSet();
      assertEquals(0, x.size());
      x.union(tps123_134);
      assertTrue(x.toString().contains(tpR23.toString()));
      assertTrue(x.toString().contains(tpR34.toString()));
      x.intersect(tps123_134);
      assertTrue(x.toString().contains(tpR23.toString()));
      assertTrue(x.toString().contains(tpR34.toString()));
      x.intersect(tps234_134);
      assertTrue(x.toString().contains(tpR34.toString()));
      assertTrue( ! x.toString().contains(tpR23.toString()));
    }

}
