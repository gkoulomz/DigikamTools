package com.koulomzin.libdigikamtools;

// FIX 1: Import the correct JUnit 5 annotations
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

// FIX 2: Ensure the standard Jupiter assertions are imported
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
          {
            //noinspection SpellCheckingInspection
            Class.forName("com.koulomzin.libdigikamtools.GroupNormalizer");
          }
        catch (ClassNotFoundException e)
          {
            // This should never happen in this context
            e.printStackTrace();
          }
      }
    private final ByteArrayOutputStream outContent  = new ByteArrayOutputStream();
    private final PrintStream           originalOut = System.out;
    private final PrintStream           originalErr = System.err;
    //noinspection SpellCheckingInspection
    private final String                db          =  "c:/users/george/documents/photolocal/digikam4.db";
    //using the tempDb ctor causes a fresh, temporary db file to be created, and discarded when done.
    // This may be A GOOD THING for some tests!!  (see note in GroupNormalizer ctor).
    private final String                tempDb      = "//"+db;

    // FIX 4: Replaced @Before (JUnit 4) with @BeforeEach (JUnit 5)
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
          {
            substring = substring.toLowerCase();
            // FIX 6: Swapped argument order for JUnit 5's assertTrue(boolean, "message")
            assertTrue(output.contains(substring),
                       "\nOutput \n[[" + output + "]]   was expected to contain: \n[[" + substring + "]]\n");
          }
      }

    // --- GroupLeaderSelector Tests ---

    @Test
    public void testMain_GroupLeaderSelector_AgeOldest()
      {
        String[] args = {tempDb, "select", "album", "/test/just2","group", "age", "oldest"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1 groups","modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_AgeNewest()
      {
        String[] args = {tempDb, "select", "album", "/test/just2","group", "age", "newest"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1 groups","modified 1 groups");
      }
    @Test
    public void testMain_GroupLeaderSelector_SizeLargest()
      {
        String[] args = {tempDb, "select", "album", "/test/just2","group", "size", "largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_just2()
      {
        String[] args = {db, "select", "album", "/test/just2", "group", "size", "largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 0 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_just2_revert()
      {
        String[] args = {db, "select", "album", "/test/just2", "group", "size", "smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest()
      {
        String[] args = {tempDb, "group", "size", "smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 26198 groups",
                             "Processing group:",
                             "Modified 26198 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest_just2()
      {
        String[] args = {tempDb, "select", "album", "/test/just2", "group", "size", "smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "Modified 1 groups");
      }
    /** if the precedence specification is bogus, nothing should happen
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_extPrecedenceUndefined()
      {
        String[] args = {db,  "select", "album", "/test/just2",  "group", "extension", "xxx,yyy"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "New leader should be same as old; do nothing.",
                             "Modified 0 groups"
                            );
      }
    /** we expect the groups to already have leader with correct precedence
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_noChange()
      {
        String[] args = {db,  "select", "album", "/test/just2",  "group", "extension", ".jpg,.cr2"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 1 groups",
                             "Processing group:",
                             "New leader should be same as old; do nothing.",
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
        String[] args = {db,  "select", "album", "/test/just2",  "group", "extension", "cr2,jpg"};
        GroupNormalizer.main(args);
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
        String[] args = {db,  "select", "album", "/test/2006_09_06 - Test Targets/",  "group", "extension", ".cr2,.jpg"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 12 groups",
                             "Processing group:",
                             "Modified 12 groups"
                            );
      }
    /** put the groups back the way they were, so ready for next test.
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_revert12()
      {
        String[] args = {db,  "select", "album", "/test/2006_09_06 - Test Targets/",  "group", "extension", ".jpg,.cr2"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 12 groups",
                             "Processing group:",
                             "Modified 12 groups"
                            );
      }

    // --- Select Action Tests ---

    @Test
    public void testMain_Select_SizeMin()
      {
        String[] args = {tempDb, "select", "size", "min=10"};
        GroupNormalizer.main(args);
        assertOutputContains("found 0 groups");
      }

    @Test
    public void testMain_Select_SizeMax100()
      {
        String[] args = {tempDb, "select", "album", "/test/2006_09_06 - Test Targets/", "size", "max=100"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 12 groups", "list of selected groups");
      }
    @Test
    public void testMain_Select_SizeMin3()
      {
        String[] args = {tempDb, "select", "size", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1633 groups","list of selected groups");
      }
    @Test
    public void testMain_Select_SizeMin10()
      {
        String[] args = {tempDb, "select", "size", "min=5"};
        GroupNormalizer.main(args);
        assertOutputContains("found 35 groups","list of selected groups");
      }

    @Test
    public void testMain_Select_SizeMinMax3_7()
      {
        String[] args = {tempDb, "select", "size", "min=3", "max=7"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1633 groups","list of selected groups");
      }

    @Test
    public void testMain_Select_SizeMinMax3_4()
      {
        String[] args = {tempDb, "select", "size", "min=3", "max=4"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1598 groups","list of selected groups");
      }
    @Test
    public void testMain_Select_SizeMinMax3_3()
      {
        String[] args = {tempDb, "select", "size", "min=3", "max=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 864 groups","list of selected groups");
      }
    @Test
    public void testMain_Select_SizeMinMax4_4()
      {
        String[] args = {tempDb, "select", "size", "min=4", "max=4"};
        GroupNormalizer.main(args);
        assertOutputContains("found 734 groups","list of selected groups");
      }
    @Test
    public void testMain_Select_SizeMaxMin_OrderInvariant()
      {
        String[] args = {tempDb, "select", "size", "max=4", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 1598 groups","list of selected groups");
      }

    @Test
    public void testMain_Select_Album()
      {
        String[] args = {tempDb, "select", "album", "/test/2006_09_06 - Test Targets/",};
        GroupNormalizer.main(args);
        assertOutputContains("found 12 groups","list of selected groups");
      }

    @Test
    public void testMain_Select_SizeAndAlbum()
      {
        String[] args = {tempDb, "select", "size", "min=1", "max=2",
        "album", "/test/2006_09_06 - Test Targets/"};
        GroupNormalizer.main(args);
        assertOutputContains("found 12 groups","list of selected groups");
      }

    @Test
    public void testMain_Select_AlbumAndSize_OrderInvariant()
      {
        String[] args = {tempDb, "select", "album", "/test/2006_09_06 - Test Targets/",
        "size", "min=1", "max=2"};
        GroupNormalizer.main(args);
        assertOutputContains("found 12 groups","list of selected groups");
      }

    // --- TagSelector Tests ---

    @Test
    public void testMain_TagSelector_Leader()
      {
        String[] args = {db, "tag", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains("TAG SELECTOR", "LEADER");
      }

    @Test
    public void testMain_TagSelector_Intersection()
      {
        String[] args = {db, "tag", "intersection"};
        GroupNormalizer.main(args);
        assertOutputContains("TAG SELECTOR", "INTERSECTION");
      }

    @Test
    public void testMain_TagSelector_Union()
      {
        String[] args = {db, "tag", "union"};
        GroupNormalizer.main(args);
        assertOutputContains("TAG SELECTOR", "UNION");
      }

    // --- LabelSelector Tests ---

    @Test
    public void testMain_LabelSelector_Leader()
      {
        String[] args = {db, "label", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains("LABEL SELECTOR", "LEADER");
      }

    @Test
    public void testMain_LabelSelector_Intersection()
      {
        String[] args = {db, "label", "intersection"};
        GroupNormalizer.main(args);
        assertOutputContains("LABEL SELECTOR", "INTERSECTION");
      }

    @Test
    public void testMain_LabelSelector_Union()
      {
        String[] args = {db, "label", "union"};
        GroupNormalizer.main(args);
        assertOutputContains("LABEL SELECTOR", "UNION");
      }

    // --- Error Handling Test ---
    @Test
    public void testMain_UsageMessage_TooFewArguments()
      {
        String[] args = {db};
        GroupNormalizer.main(args);
        assertOutputContains("Usage: GroupNormalizer <db_path> <action> [qualifiers...]");
      }
  }
