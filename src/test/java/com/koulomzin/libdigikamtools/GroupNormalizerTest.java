package com.koulomzin.libdigikamtools;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.Assert.assertTrue;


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
     * A static method annotated with @BeforeClass is run by JUnit once, before any tests are run
     * and before any classes with the Junit @Before annotation are loaded.  This assures that
     * System.out is saved into CONSOLE before any tests run.
     * <p>
     * Class.forName() explicitly loads the GroupNormalizer class, which will trigger the
     * initialization of its CONSOLE field at the correct time.
     */
    @BeforeClass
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
    private final String                db          = "C:/Users/George/Documents/PhotoLocal" +
                                                      "/digikam4.db";

    @Before
    public void setUpStreams()
      {
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(outContent));
      }

    @After
    public void restoreStreams()
      {
        System.setOut(originalOut);
        System.setErr(originalErr);
      }

    private void assertOutputContains(String... substrings)
      {
        String output = outContent.toString().toLowerCase();
        //System.out.println("output is: "+output);
        for (String substring : substrings)
          {   //System.out.println("expected substring: "+substring);
            substring = substring.toLowerCase();
            assertTrue("\nOutput \n[[" + output + "]]   was expeced to contain: \n[[" + substring + "]]\n",
                       output.contains(substring));
          }
      }

    // --- GroupLeaderSelector Tests ---

    @Test
    public void testMain_GroupLeaderSelector_AgeOldest()
      {
        String[] args = {db, "group", "age", "oldest"};
        GroupNormalizer.main(args);
        assertOutputContains("c:/users/george/documents/photolocal/digikam4.db, group, age, oldest",
                             "Group Leader Selector: byAge=MAX");
      }

    @Test
    public void testMain_GroupLeaderSelector_AgeNewest()
      {
        String[] args = {db, "group", "age", "newest"};
        GroupNormalizer.main(args);
        assertOutputContains("Group Leader Selector: byAge=MIN");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest()
      {
        String[] args = {db, "group", "size", "largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Group Leader Selector: bySize=MAX");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest()
      {
        String[] args = {db, "group", "size", "smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Group Leader Selector: bySize=MIN");
      }

    @Test
    public void testMain_GroupLeaderSelector_Extension()
      {
        String[] args = {db, "group", "extension", "jpg,png,gif"};
        GroupNormalizer.main(args);
        assertOutputContains("Group Leader Selector: ByExtension='jpg,png,gif'");
      }

    // --- Select Action Tests ---

    @Test
    public void testMain_Select_SizeMin()
      {
        String[] args = {db, "select", "size", "min=10"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "min=10");
      }

    @Test
    public void testMain_Select_SizeMax()
      {
        String[] args = {db, "select", "size", "max=100"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "max=100");
      }

    @Test
    public void testMain_Select_SizeMinMax()
      {
        String[] args = {db, "select", "size", "min=10", "max=100"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "min=10", "max=100");
      }

    @Test
    public void testMain_Select_SizeMaxMin_OrderInvariant()
      {
        String[] args = {db, "select", "size", "max=100", "min=10"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "min=10", "max=100");
      }

    @Test
    public void testMain_Select_Album()
      {
        String[] args = {db, "select", "album", "/path/to/album"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "subAlbum='/path/to/album'");
      }

    @Test
    public void testMain_Select_SizeAndAlbum()
      {
        String[] args = {db, "select", "size", "min=5", "max=50", "album", "/my/album"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "min=5", "max=50", "album='/my/album'");
      }

    @Test
    public void testMain_Select_AlbumAndSize_OrderInvariant()
      {
        String[] args = {db, "select", "album", "/my/album", "size", "min=5", "max=50"};
        GroupNormalizer.main(args);
        assertOutputContains("SELECT", "min=5", "max=50", "album='/my/album'");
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
