package com.koulomzin.libdigikamtools;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.sql.SQLException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Tests for the argument parsing and initialization logic in GroupNormalizer's main method.
 */
public class GroupNormalizerTest
  {
    //redirect stdout to Console because Junit will hijack stdout.
    private static final PrintStream CONSOLE = System.out;

    /**
     * setUpClass() forces the GroupNormalizer class to be loaded and its static
     * CONSOLE field to be initialized *before* any test stream redirection happens.
     * A static method annotated with @BeforeAll is run by JUnit once, before any tests are run
     * and before any classes with the Junit @BeforeEach annotation are loaded.  This assures that
     * System.out is saved into CONSOLE before any tests run.
     * <p>
     * Class.forName() explicitly loads the GroupNormalizer class, which will trigger the
     * initialization of its CONSOLE field at the correct time.
     */
    // FIX 3: Replaced @BeforeClass (JUnit 4) with @BeforeAll (JUnit 5)
    @BeforeAll
    public static void setUpClass()
      {
        try
          { Class.forName("com.koulomzin.libdigikamtools.GroupNormalizer");
          }
        catch (ClassNotFoundException e)
          { e.printStackTrace();
          }
      }
    private final String db     =  "//c:/users/george/documents/photolocal/DigikamDB/digikam4.db";
    //using the tempDb ctor causes a fresh, temporary db file to be created, and discarded when done.
    // This may be A GOOD THING for some tests!!  (see note in GroupNormalizer ctor).
    private final String testDb = "//c:/users/george/documents/photolocal/DigikamTEST/digikam4.db";
    private final String largeTestDb = "//c:/users/george/documents/photolocal/DigikamLargeTest/digikam4.db";

    private final ByteArrayOutputStream outContent  = new ByteArrayOutputStream();
    private final PrintStream           originalOut = System.out;
    private final PrintStream           originalErr = System.err;
    //noinspection SpellCheckingInspection
    @BeforeEach
    public void setUpStreams()
      {
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(outContent));
      }

    // FIX 5: Replaced @After (JUnit 4) with @AfterEach (JUnit 5)
    @AfterEach
    public void restoreStreams()
      {
        System.setOut(originalOut);
        System.setErr(originalErr);
      }

    private void assertOutputContains(String... substrings)
      {
        String output = outContent.toString().toLowerCase();
        for (String substring : substrings)
          { substring = substring.toLowerCase();
            assertTrue(output.contains(substring),
                       "\nOutput \n[[" + output + "]]   was expected to contain: \n[[" + substring + "]]\n");
          }
      }
    /// //////////////////////////////////////////////////////
    // --- simple GroupLeaderSelector, without prior group selection
    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest()
      { //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb, "leader", "size=smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 13 groups",
                               "Modified 0 groups");
      }
    @Test
    public void testMain_GroupLeaderSelector_SizeLargest()
      { //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb, "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 13 groups",
                             "Modified 13 groups");
      }

    @Test
    public void testMain_noOp_min_size_0()
      {
        String[] args = {testDb, "select", "size","min=0","none"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 13 groups");

      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_withSelect()
      {
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums under /just2",
                             "1 groupls matching criteria found",
                             "found 1 groups",
                             "modified 0 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest_withSelect()
      {
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums under /just2",
                             "1 groupls matching criteria found",
                             "found 1 groups",
                             "modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_AgeOldest()
      {
        String[] args = {testDb, "select", "album", "/just2", "leader", "age=oldest"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1 groups","modified 1 groups");
      }




    /// //////////////////////////////////////////////////////////////////////
    /// Select album tests
    @Test
    public void testMain_GroupLeaderSelector_AgeNewest()
      {
        String[] args = {testDb, "select", "album", "/just2","leader", "age=newest"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1 groups","modified 0 groups");
      }



    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_just2()
      {
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 0 groups");
      }

    /**
     * This test depends on the results of the last, but that does not work when path
     * starts with //.
     */
    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_just2_revert()
      { if ( testDb.startsWith("//"))
        { String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
          GroupNormalizer.main(args);
          assertOutputContains("found 1 groups",
                               "processing group:",
                               "modified 1 groups");
        }
        else
        { String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
          GroupNormalizer.main(args);
          assertOutputContains("Found 1 groups",
                               "Processing group:",
                               "Modified 0 groups");

        }
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest_just2()
      {
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 0 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_sizeLargest_just2()
      {
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 1 groups");
      }

    /** if the precedence specification is bogus, nothing should happen
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_extPrecedencePoorlydefined()
      {
        String[] args = {testDb,  "select", "album", "/just2",  "leader", "extension=.xxx,.yyy"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "New leader would be same as old; do nothing.",
                             "Modified 0 groups"
                            );
      }
    /** we expect the groups to already have leader with correct precedence
     * This fails if testDb starts with "//"
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_noChange()
      {
        String[] args = {testDb,  "select", "album", "/just2",  "leader", "extension=.jpg,.cr2"};
        GroupNormalizer.main(args);
        if ( testDb.startsWith("//"))
          assertOutputContains("Found 1 groups",
                               "Processing group:",
                               "New leader would be same as old; do nothing.",
                               "Modified 1 groups"
                              );
        else
          assertOutputContains("Found 1 groups",
                               "Processing group:",
                               "New leader would be same as old; do nothing.",
                               "Modified 0 groups"
                              );
      }
    /** If the extension precedence definition does not have dots, extensions do not match and
     * nothing happens.
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_changeIllegalExtSpecified()
      {
        String[] args = {testDb,  "select", "album", "/just2",  "leader", "extension=.cr2,.xxx,.jpg"};
        GroupNormalizer.main(args);
        if (testDb.startsWith("//"))
           assertOutputContains("Found 1 groups",
                                 "Processing group:",
                                 "Modified 0 groups"
                                );
        else
          assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 0 groups"
                            );
      }

    /** these groupls have .jpg as leader; make them have .cr2
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_change12()
      {
        String[] args = {testDb,  "select", "album", "/2006_09_06 - Test Targets",  "leader", "extension=.cr2,.jpg"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums",
                               "found 12 groups",
                               "processing group:",
                               "modified 0 groups"
                              );
      }
    /** put the groups back the way they were, so ready for next test.
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_revert12()
      {
        String[] args = {testDb,  "select", "album", "/2006_09_06 - Test Targets",  "leader", "extension=.jpg,.cr2"};
        GroupNormalizer.main(args);
        assertOutputContains("",
                             "Found 12 groups",
                             "Processing group:",
                             "Modified 0 groups"
                            );
      }

    // --- Select Action Tests ---

    @Test
    public void testMain_Select_SizeMin()
      {
        String[] args = {testDb, "select", "size", "min=10"};
        GroupNormalizer.main(args);
        assertOutputContains("found 0 groups");
      }

    @Test
    public void testMain_Select_SizeMax100()
      { //fixme:
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets", "select", "size", "max=100"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums under /2006_09_06 - test targets",
                             "found 12 groups",
                             "modified 0 groups");
      }

    @Test
    public void testMain_Select_SizeMin3()
      {
        String[] args = {testDb, "select", "size", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 0 groups");
      }
    @Test
    public void testMain_Select_SizeMin5()
      {
        String[] args = {largeTestDb, "select", "size", "min=5"};
        GroupNormalizer.main(args);
        assertOutputContains("found 35 groups",
                             "warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeMinMax3_7()
      {
        String[] args = {largeTestDb, "select", "size", "min=3", "max=7"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1633 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeMinMax3_4()
      {
        String[] args = {largeTestDb, "select", "size", "min=3", "max=4"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1598 groups","warning: no actions specified");
      }
    @Test
    public void testMain_Select_SizeMinMax3_3()
      {
        String[] args = {largeTestDb, "select", "size", "min=3", "max=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 864 groups","warning: no actions specified");
      }
    @Test
    public void testMain_Select_SizeMinMax4_4()
      {
        String[] args = {largeTestDb, "select", "size", "min=4", "max=4"};
        GroupNormalizer.main(args);
        assertOutputContains("found 734 groups","warning: no actions specified");
      }
    @Test
    public void testMain_Select_SizeMaxMin_OrderInvariant()
      {
        String[] args = {largeTestDb, "select", "size", "max=4", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1598 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_Album()
      {
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets/"};
        GroupNormalizer.main(args);
        assertOutputContains("found 12 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeAndAlbum()
      {
        String[] args = {testDb, "select", "size", "min=1", "max=2",
        "album", "/2006_09_06 - Test Targets/"};
        GroupNormalizer.main(args);
        assertOutputContains("found 12 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_AlbumAndSize_OrderInvariant()
      {
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets/",
        "size", "min=1", "max=2"};
        GroupNormalizer.main(args);
        assertOutputContains("found 12 groups","warning: no actions specified");
      }

    // --- TagSelector Tests ---

    @Test
    public void testMain_TagSelector_Leader()
      {
        String[] args = {testDb, "tag", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 13 groups", "Leader: 484");//fixme: not sure this is right....
      }

    @Test
    public void testMain_TagSelector_Intersection()//fixme: fails
      {
        String[] args = {testDb, "tag", "intersection"};
        GroupNormalizer.main(args);
        assertOutputContains("TAG SELECTOR", "INTERSECTION");
      }

    @Test
    public void testMain_TagSelector_Union()//fixme: fails
      {
        String[] args = {testDb, "tag", "union"};
        GroupNormalizer.main(args);
        assertOutputContains("TAG SELECTOR", "UNION");
      }

    // --- LabelSelector Tests ---

    @Test
    public void testMain_LabelSelector_Leader()//fixme: fails
      {
        String[] args = {testDb, "label", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains("LABEL SELECTOR", "LEADER");
      }

    @Test
    public void testMain_LabelSelector_Intersection()
      {
        String[] args = {testDb, "label", "intersection"};
        GroupNormalizer.main(args);
        assertOutputContains("LABEL SELECTOR", "INTERSECTION");
      }

    @Test
    public void testMain_LabelSelector_Union()
      {
        String[] args = {testDb, "label", "union"};
        GroupNormalizer.main(args);
        assertOutputContains("LABEL SELECTOR", "UNION");
      }

    // --- Error Handling Test ---
    @Test
    public void testMain_UsageMessage_TooFewArguments()
      {
        String[] args = {testDb};
        GroupNormalizer.main(args);
        assertOutputContains("Usage: GroupNormalizer <db_path> <action> [qualifiers...]");
      }

    // --- Unit Tests for computeGroupUnifiedTags ---

    private TagSet createTagSet(Tag... tags) {
        return new TagSet(tags);
    }

    private static class TestableGroupNormalizer extends GroupNormalizer
      { private  TagSet        imageTagsSet = null;
        public TestableGroupNormalizer() throws SQLException
          { // Use in-memory DB to satisfy the constructor, though we won't use the connection for these tests
            super(":memory:");
          }
//Fixme:
//        public void setImageTags(int imageId, TagSet TagSet)
//          { TagSet newTagSet = new TagSet();
//            //TagSet tp = new TagSet(TagSet);
//            newTagSet.addAll(TagSet);
//            imageTagsSet = newTagSet;
//          }

        @Override
        protected TagSet getImageTags(int imageId)
          { return imageTagsSet;
          };
        }

//fixme:
//    @Test
//    public void testComputeGroupUnifiedTags_Leader() throws SQLException {
//        TestableGroupNormalizer normalizer = new TestableGroupNormalizer();
//
//        Tag root = new Tag(1, 0, "Root");
//        Tag tagA = new Tag(2, 1, "A");
//
//        TagSet pathA = createTagSet(root, tagA);
//
//        TagSet leaderPaths = new TagSet();
//        leaderPaths.add(pathA);
//
//        // Set tags for Leader (ID 100)
//        normalizer.setImageTags(100, leaderPaths);
//
//        // Create group with Leader 100 and member 101
//        Map.Entry<Integer, List<Integer>> group = new AbstractMap.SimpleEntry<>(100, Arrays.asList(100, 101));
//
//        TagSet result = normalizer.computeGroupUnifiedTags(group, Keyword.LEADER_TAG_UNIFIER);
//
//        assertEquals(1, result.size(), "Leader selection should return exactly the leader's tags");
//        assertTrue(result.contains(pathA), "Result should contain the leader's tag path");
//    }
//
//    @Test
//    public void testComputeGroupUnifiedTags_Union() throws SQLException {
//        TestableGroupNormalizer normalizer = new TestableGroupNormalizer();
//
//        Tag root = new Tag(1, 0, "Root");
//        Tag tagA = new Tag(2, 1, "A");
//        Tag tagB = new Tag(3, 1, "B");
//
//        TagSet pathA = createTagSet(root, tagA);
//        TagSet pathB = createTagSet(root, tagB);
//
//        // Leader: {A}
//        TagSet tags1 = new TagSet();
//        tags1.add(pathA);
//        normalizer.setImageTags(100, tags1);
//
//        // Member: {B}
//        TagSet tags2 = new TagSet();
//        tags2.add(pathB);
//        normalizer.setImageTags(101, tags2);
//
//        Map.Entry<Integer, List<Integer>> group = new AbstractMap.SimpleEntry<>(100, Arrays.asList(100, 101));
//
//        TagSet result = normalizer.computeGroupUnifiedTags(group, Keyword.UNION_UNIFIER);
//
//        assertEquals(2, result.size(), "Union should contain both tags");
//        assertTrue(result.contains(pathA));
//        assertTrue(result.contains(pathB));
//    }
//
//    @Test
//    public void testComputeGroupUnifiedTags_Intersection() throws SQLException {
//        TestableGroupNormalizer normalizer = new TestableGroupNormalizer();
//
//        Tag root = new Tag(1, 0, "Root");
//        Tag tagA = new Tag(2, 1, "A");
//        Tag tagB = new Tag(3, 1, "B");
//
//        TagSet pathA = createTagSet(root, tagA);
//        TagSet pathB = createTagSet(root, tagB);
//
//        // Leader: {A, B}
//        TagSet tags1 = new TagSet();
//        tags1.add(pathA);
//        tags1.add(pathB);
//        normalizer.setImageTags(100, tags1);
//
//        // Member: {B}
//        TagSet tags2 = new TagSet();
//        tags2.add(pathB);
//        normalizer.setImageTags(101, tags2);
//        TagSet tags100 = normalizer.getImageTags(100);
//        TagSet tags101 = normalizer.getImageTags(101);
//
//        Map.Entry<Integer, List<Integer>> group = new AbstractMap.SimpleEntry<>(100, Arrays.asList(100, 101));
//
//        TagSet result = normalizer.computeGroupUnifiedTags(group, Keyword.INTERSECTION_UNIFIER);
//
//        assertEquals(0, result.size(), "Intersection should only contain common tags");
//        assertTrue(result.contains(pathB), "Intersection should contain tag B");
//    }
  }
