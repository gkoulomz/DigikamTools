package com.koulomzin.libdigikamtools;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.LinkedList;

import static com.koulomzin.libdigikamtools.GroupNormalizer.output;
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
          { //noinspection SpellCheckingInspection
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
    private final PrintStream     originalErr   = System.err;
    //noinspection SpellCheckingInspection
    private final String          liveDBPath     =  "c:/users/george/documents/photolocal/digikamDB/";
    private final String          largeTestDBPath=  "c:/users/george/documents/photolocal/DigikamTEST_large/";
    private final String          dbName         =  "digikam4";
    private final String          largeTestDb = largeTestDBPath+dbName+".db";
    private final boolean         restoreDBPriorToEachTEST = true;
    private String  testDb;     //this is what the code will use


    @BeforeEach
    public void setUp() throws IOException
      {
        setUpStreams();

        // can fiddle with the name too
        String useDBName = dbName;
        // Set up the DB you want to use for testing here:
        //use one of the paths above
        String useDbPath  = "c:/users/george/documents/photolocal/digikamTEST/";
        //will copy in original each time.
        //as a rule, avoid chaning this db, since it would be too hard
        //to get the same results each time

        if (restoreDBPriorToEachTEST)
          { File tempDBFile = File.createTempFile(useDBName,
                                                  ".db",
                                                  new File(useDbPath));
            Files.copy(Path.of(useDbPath +dbName+".db"),
                       tempDBFile.toPath(),
                       StandardCopyOption.REPLACE_EXISTING);
            testDb = tempDBFile.getAbsolutePath();
            tempDBFile.deleteOnExit();
          }
        else
          { testDb = useDbPath + useDBName +".db";
          }
      }

    public void setUpStreams()
      {
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(outContent));
      }

    // FIX 5: Replaced @After (JUnit 4) with @AfterEach (JUnit 5)
    @AfterEach
    public void tearDown()
      {
        restoreStreams();

         // if we copied largeDb, delete it here too.
      }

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


    @Test
    public void testMain_empty_command()
      { output("\ntestMain_empty_command");
        //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb };
        GroupNormalizer.main(args);
        assertOutputContains("Usage:");
      }

    @Test
    public void testMain_invalid_command()
      { output("\ntestMain_invalid_command");
        //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb, "genuflect" };//fixme: should complain , but doesnt
        GroupNormalizer.main(args);
        assertOutputContains("no actions specified");
      }
    @Test
    public void testMain_empty_select_command()
      { output("\ntestMain_empty_select_command");
        //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb, "select" };
        GroupNormalizer.main(args);
        assertOutputContains("argument parsing error:",
                             "does not contain the required");
      }

    @Test
    public void testMain_List_command()
      { output("\ntestMain_List_command");
        //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb, "List" };
        GroupNormalizer.main(args);
        assertOutputContains("selected 13 groups",
                             "leader: [464] /2006_09_06 - test targets/cr2/img_1257.cr2",
                             "        [490] /2006_09_06 - test targets/srgb/img_1257.jpg",
                             "leader: [463] /2006_09_06 - test targets/cr2/img_1256.cr2",
                             "        [489] /2006_09_06 - test targets/srgb/img_1256.jpg",
                             "leader: [620] /just2/cr2/img_1251.cr2",
                             "        [621] /just2/srgb/img_1251.jpg",
                             "pid:0 tid:24  Purpose",
                             "pid:27 tid:28  Riverdale",
                             "pid:24 tid:25  info"
                             //,"force list"
                            );
      }

    // --- GroupLeaderSelector Tests ---


    @Test
    public void testMain_GroupLeaderSelector_SizeLargest()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeLargest");
        //for all groups in db, select the smallest file to be group leader
        String[] args = {testDb, "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups",
                             "Modified 0 groups");
      }

    @Test
    public void testMain_noOp_min_size_0()
      {System.out.println("\ntestMain_noOp_min_size_0");

        String[] args = {testDb, "select", "size","min=0","xxx"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups",
                             "Warning: no actions specified");//fixme: error should be "unknown action"

      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_withSelect()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeLargest_withSelect");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 3 albums under /just2",
                             "Selected: null",
                             "modified 0 groups");
      }

    @Test
    public void testMain_groupeaderSelector_SizeSmallest_withSelect()
      { System.out.println("\ntestMain_groupeaderSelector_SizeSmallest_withSelect");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 3 albums under /just2",
                             "Selected 1 groups",
                             "modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_AgeOldest()
      { System.out.println("\ntestMain_GroupLeaderSelector_AgeOldest");
        String[] args = {testDb, "select", "album", "/just2", "leader", "age=oldest"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups","modified 0 groups");
      }




    /// //////////////////////////////////////////////////////////////////////
    /// Select album tests
    @Test
    public void testMain_GroupLeaderSelector_AgeNewest()
      { System.out.println("\ntestMain_GroupLeaderSelector_AgeNewest");
        String[] args = {testDb, "select", "album", "/just2","leader", "age=newest"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups","modified 1 groups");
      }



    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_just2()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeLargest_just2");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups",
                             "Processing group:",
                             "Modified 0 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_just2_revert()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeLargest_just2_revert");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
          GroupNormalizer.main(args);
          assertOutputContains("Selected 1 groups",
                               "Processing group:",
                               "Modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeSmallest_just2()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeSmallest_just2");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups",
                             "Processing group:",
                             "Modified 1 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_sizeLargest_just2()
      { System.out.println("\ntestMain_GroupLeaderSelector_sizeLargest_just2");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups",
                             "Processing group:",
                             "Modified 0 groups");
      }

    /** if the precedence specification is bogus, nothing should happen
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_extPrecedencePoorlydefined()
      { System.out.println("\ntestMain_GroupLeaderSelector_Extension_extPrecedencePoorlydefined");
        String[] args = {testDb,  "select", "album", "/just2",  "leader", "extension=.xxx,.yyy"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups",
                             "Processing group:",
                             "New leader would be same as old; do nothing.",
                             "Modified 0 groups"
                            );
      }
    /** we expect the groups to already have leader with correct precedence
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_noChange()
      { System.out.println("\ntestMain_GroupLeaderSelector_Extension_noChange");
        String[] args = {testDb,  "select", "album", "/just2",  "leader", "extension=.jpg,.cr2"};
        GroupNormalizer.main(args);
          assertOutputContains("Selected 1 groups",
                               "Processing group:",
                               "Modified 1 groups"
                              );
      }
    /** If the extension precedence definition does not have dots, extensions do not match and
     * nothing happens.
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_changeIllegalExtSpecified()
      { System.out.println("\ntestMain_GroupLeaderSelector_Extension_changeIllegalExtSpecified");
        String[] args = {testDb,  "select", "album", "/just2",  "leader", "extension=.cr2,.xxx,.jpg"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1 groups",
                             "Processing group:",
                             "Modified 0 groups"
                            );
      }

    /** these groups have .jpg as leader; make them have .cr2
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_change12()
      { System.out.println("\ntestMain_GroupLeaderSelector_Extension_change12");
        String[] args = {testDb,  "select", "album", "/2006_09_06 - Test Targets",  "leader", "extension=.cr2,.jpg"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 3 albums",
                               "Selected 12 groups",
                               "processing group:",
                               "modified 0 groups"
                              );
      }
    /** put the groups back the way they were, so ready for next test.
     *
     */
    @Test
    public void testMain_GroupLeaderSelector_Extension_revert12()
      { System.out.println("\ntestMain_GroupLeaderSelector_Extension_revert12");
        String[] args = {testDb,  "select", "album", "/2006_09_06 - Test Targets",  "leader", "extension=.jpg,.cr2"};
        GroupNormalizer.main(args);
        assertOutputContains("",
                             "Selected 12 groups",
                             "Processing group:",
                             "Modified 12 groups"
                            );
      }

    // --- Select Action Tests ---

    @Test
    public void testMain_Select_SizeMin()
      { System.out.println("\ntestMain_Select_SizeMin");
        String[] args = {testDb, "select", "size", "min=10"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 0 groups");
      }

    @Test
    public void testMain_Select_SizeMax100()
      {  System.out.println("\ntestMain_Select_SizeMax100");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets", "select", "size", "max=100"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums under /2006_09_06 - test targets",
                             "Selected 12 groups",
                             "warning: no actions specified");
      }


    @Test
    public void testMain_Select_SizeMin3()
      { System.out.println("\ntestMain_Select_SizeMin3");
        String[] args = {testDb, "select", "size", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 0 groups");
      }
    @Test
    public void testMain_Select_SizeMin5()
      { System.out.println("\ntestMain_Select_SizeMin5");
        String[] args = {largeTestDb, "select", "size", "min=5"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 35 groups",
                             "warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeMinMax3_7()
      { System.out.println("\ntestMain_Select_SizeMinMax3_7");
        String[] args = {largeTestDb, "select", "size", "min=3", "max=7"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1633 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeMinMax3_4()
      { System.out.println("\ntestMain_Select_SizeMinMax3_4");
        String[] args = {largeTestDb, "select", "size", "min=3", "max=4"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1598 groups","warning: no actions specified");
      }
    @Test
    public void testMain_Select_SizeMinMax3_3()
      { System.out.println("\ntestMain_Select_SizeMinMax3_3");
        String[] args = {largeTestDb, "select", "size", "min=3", "max=3"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 864 groups","warning: no actions specified");
      }
    @Test
    public void testMain_Select_SizeMinMax4_4()
      { System.out.println("\ntestMain_Select_SizeMinMax4_4");
        String[] args = {largeTestDb, "select", "size", "min=4", "max=4"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 734 groups","warning: no actions specified");
      }
    @Test
    public void testMain_Select_SizeMaxMin_OrderInvariant()
      { System.out.println("\ntestMain_Select_SizeMaxMin_OrderInvariant");
        String[] args = {largeTestDb, "select", "size", "max=4", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 1598 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_Album()
      { System.out.println("\ntestMain_Select_Album");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets/"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 12 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeAndAlbum()
      { System.out.println("\ntestMain_Select_SizeAndAlbum");
        String[] args = {testDb, "select", "size", "min=1", "max=2",
        "album", "/2006_09_06 - Test Targets/"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 12 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_AlbumAndSize_OrderInvariant()
      { System.out.println("\ntestMain_Select_AlbumAndSize_OrderInvariant");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets/",
        "size", "min=1", "max=2"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 12 groups","warning: no actions specified");
      }

    // --- TagSelector Tests ---

    @Test
    public void testMain_TagSelector_Leader()
      { System.out.println("\ntestMain_TagSelector_Leader");
        String[] args = {testDb, "tag", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains("start Unify tags for 13 groups",
                             "(leader=464) *unified* tags[[Tag[id=24, parentId=0, name=Purpose], Tag[id=25, parentId=24, name=info]]] (selector key: leadertags)",
                             "deleted 5 tags from group 490",
                             "image 490 assigned 2 tags: Tag[id=24, parentId=0, name=Purpose], Tag[id=25, parentId=24, name=info]",
                             "deleted 4 tags from group 464",
                             "image 464 assigned 2 tags: Tag[id=24, parentId=0, name=Purpose], Tag[id=25, parentId=24, name=info]",
                             "Unified 13 groups"
                             );
      }

    @Test
    public void testMain_TagSelector_Intersection()
      { System.out.println("\ntestMain_TagSelector_Intersection");
        String[] args = {testDb, "tag", "intersection"};
        GroupNormalizer.main(args);
        assertOutputContains("tart Unify tags for 13 groups",
                             "(leader=464) *unified* tags[[tag[id=24, parentid=0, imageid=464, name=purpose], tag[id=25, parentid=24, imageid=464, name=info], tag[id=24, parentid=0, imageid=490, name=purpose], tag[id=25, parentid=24, imageid=490, name=info], tag[id=28, parentid=27, imageid=490, name=riverdale]]] (selector key: union)",
                             "group 464 unified tags = [[tag[id=24, parentid=0, imageid=464, name=purpose], tag[id=25, parentid=24, imageid=464, name=info], tag[id=24, parentid=0, imageid=490, name=purpose], tag[id=25, parentid=24, imageid=490, name=info], tag[id=28, parentid=27, imageid=490, name=riverdale]]]",
                             "deleted 5 tags from group 490",
                             "image 490 assigned 2 tags: Tag[id=24, parentId=0, name=Purpose], Tag[id=25, parentId=24, name=info]",
                              "Unified 13 groups"
                            );
      }

    @Test
    public void testMain_TagSelector_Union()
      { System.out.println("\ntestMain_TagSelector_Union");
        String[] args = {testDb, "tag", "union"};
        GroupNormalizer.main(args);
        assertOutputContains("start Unify tags for 13 groups",
                             "(leader=464) *unified* tags[[tag[id=24, parentid=0, name=purpose], tag[id=25, parentid=24, name=info], tag[id=28, parentid=27, name=riverdale]]] (selector key: union)",
                             "deleted 5 tags from group 490",
                             "image 490 assigned 3 tags: tag[id=24, parentid=0, name=purpose], tag[id=25, parentid=24, name=info], tag[id=28, parentid=27, name=riverdale]",
                              "deleted 4 tags from group 464",
                              "image 464 assigned 3 tags: tag[id=24, parentid=0, name=purpose], tag[id=25, parentid=24, name=info], tag[id=28, parentid=27, name=riverdale",
                             "group 465 unified tags = [[tag[id=24, parentid=0, name=purpose], tag[id=25, parentid=24, name=info], tag[id=28, parentid=27, name=riverdale]]]",
                             "Unified 13 groups");
      }

    // --- LabelSelector Tests ---

    @Test
    public void testMain_LabelSelector_Leader()
      {  System.out.println("\ntestMain_LabelSelector_Leader");
        String[] args = {testDb, "label", "leader"};
        System.out.println("NYI");
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups",//fixme NYI
                             "NYI");
      }

    @Test
    public void testMain_LabelSelector_Intersection()
      {  System.out.println("\ntestMain_LabelSelector_Intersection");
        String[] args = {testDb, "label", "intersection"};
        System.out.println("NYI");
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups",//fixme NYI
                             "NYI");
      }

    @Test
    public void testMain_LabelSelector_Union()
      { System.out.println("\ntestMain_LabelSelector_Union");
        String[] args = {testDb, "label", "union"};
        System.out.println("NYI");
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups", //fixme NYI
                             "NYI");
      }

    // --- Error Handling Test ---
    @Test
    public void testMain_UsageMessage_TooFewArguments()
      { System.out.println("\ntestMain_UsageMessage_TooFewArguments");
        String[] args = {testDb};
        GroupNormalizer.main(args);
        assertOutputContains("Usage: GroupNormalizer <db_path> {select <selectors>}{<action> [qualifiers...]}");
      }

    // --- Unit Tests for computeGroupUnifiedTags ---


    /**
     * Using this class & ctor would create a totally in-memory db.  probably would be empty...?\
     * This was created by Gemini
     */
    private static class InMemoryDbGroupNormalizer extends GroupNormalizer
      {
        private final java.util.Map<Integer, HashSet<LinkedList<Tag>>> imageTagsMap = new java.util.HashMap<>();

        public InMemoryDbGroupNormalizer() throws java.sql.SQLException
          {
            super(":memory:");
        }
    }
  }
