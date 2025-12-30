/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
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
 * Tests 48 different command line scenarios.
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
          {
            // This should never happen in this context
            e.printStackTrace();
          }
      }
    private final ByteArrayOutputStream outContent  = new ByteArrayOutputStream();
    private final PrintStream           originalOut = System.out;
    private final PrintStream     originalErr   = System.err;
    private final String          liveDBPath     =  "c:/users/george/documents/photolocal/digikamDB/";
    private final String          largeTestDBPath=  "c:/users/george/documents/photolocal/DigikamTEST_large/";
    private final String          dbName         =  "digikam4";
    private final String          largeTestDb    = largeTestDBPath+dbName+".db";
    private final boolean         restoreDBAfterEachTEST = true;
    private String                testDb;     //this is what the code will use


    @BeforeEach
    public void setUp() throws IOException
      {
        if (!restoreDBAfterEachTEST)
          { System.out.println("\n\n==============================\n WARNING DB CHANGES WILL STICK \n================================");
          }
        setUpStreams();

        // can fiddle with the name too
        String useDBName = dbName;
        // Set up the DB you want to use for testing here:
        //use one of the paths above
        String useDbPath  = "c:/users/george/documents/photolocal/digikamTEST/";
        //will copy in original each time.
        //as a rule, avoid chaning this db, since it would be too hard
        //to get the same results each time

        if (restoreDBAfterEachTEST)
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
        assertOutputContains("selected 336 groups",
                             "leader: [464] /2006_09_06 - test targets/cr2/img_1257.cr2",
                             "        [490] /2006_09_06 - test targets/srgb/img_1257.jpg",
                             "leader: [463] /2006_09_06 - test targets/cr2/img_1256.cr2",
                             "        [489] /2006_09_06 - test targets/srgb/img_1256.jpg",
                             "leader: [620] /just2/cr2/img_1251.cr2",
                             "        [621] /just2/srgb/img_1251.jpg",
                             "pid:0 tid:24  Purpose",
                             "pid:27 tid:28  Riverdale",
                             "pid:24 tid:25  info",
                             "Listed 336 groups with total of 680 members and 1031 tags."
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
        assertOutputContains("Selected 336 groups",
                             "Modified 325 groups");
      }

    @Test
    public void testMain_noOp_min_size_0()
      {System.out.println("\ntestMain_noOp_min_size_0");

        String[] args = {testDb, "select", "size","min=0","xxx"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 336 groups",

                             "Warning: no actions specified");//fixme: should complain about XXX

      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_withSelect()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeLargest_withSelect");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 3 albums at /just2",
                             "Selected: null",
                             "modified 0 groups");
      }

    @Test
    public void testMain_GroupLeaderSelector_SizeLargest_withSelect_list()
      { System.out.println("\ntestMain_GroupLeaderSelector_SizeLargest_withSelect");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=largest","list"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 3 albums at /just2",
                             "Selected 1 groups",
                             "modified 0 groups",
                            "Listed 1 groups with total of 2 members and 4 tags"
                            //,"force error"
                            );
      }
    @Test
    public void testMain_groupeaderSelector_SizeSmallest_withSelect_list()
      { System.out.println("\ntestMain_groupeaderSelector_SizeSmallest_withSelect_list");
        String[] args = {testDb, "select", "album", "/just2", "leader", "size=smallest","list"};
        GroupNormalizer.main(args);
        assertOutputContains("Found 3 albums at /just2",
                             "Selected 1 groups",
                             "modified 1 groups"
                            //,"forced error"
                             );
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
                               "Selected 11 groups",
                               "processing group:",
                               "modified 1 groups"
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
                             "Selected 11 groups",
                             "Processing group:",
                             "Modified 11 groups"
                            );
      }

    // --- Select Action Tests ---

    @Test
    public void testMain_Select_SizeMin10()
      { System.out.println("\ntestMain_Select_SizeMin10");
        String[] args = {testDb, "select", "size", "min=10"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 0 groups");
      }

    @Test
    public void testMain_Select_SizeMin0()
      { System.out.println("\ntestMain_Select_SizeMin0");
        String[] args = {testDb, "select", "size", "min=0"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 336 groups");
      }

    @Test
    public void testMain_Select_SizeMin3()
      { System.out.println("\ntestMain_Select_SizeMin3");
        String[] args = {testDb, "select", "size", "min=3"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 3 groups",
                             "warning: no actions specified");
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
    public void testMain_all_in_tree()
      {  System.out.println("\ntestMain_all_in_tree");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2006_09_06 - test targets",
                             "Selected 11 groups",
                             "warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeMax100()
      {  System.out.println("\ntestMain_Select_SizeMax100");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets", "select", "size", "max=100"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2006_09_06 - test targets",
                             "Selected 11 groups",
                             "warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeMax3()
      {  System.out.println("\ntestMain_Select_SizeMax3");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets", "size", "max=3"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2006_09_06 - test targets",
                             "Selected 10 groups",
                             "warning: no actions specified"
                            //,"force error"
                            );
      }

    @Test
    public void testMain_Select_Size4_10()
      {  System.out.println("\ntestMain_Select_SizeMax4_10");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets", "size", "min=4","max=10"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2006_09_06 - test targets",
                             "Selected 1 groups",
                             "warning: no actions specified"
                            //,"force error"
                             );
      }

   //fixme: if I put an extra select in for size, size does not work, silently!!!!
    // e.g.: "select", "album", "/2006_09_06 - Test Targets", "select","size", "max=1","list"
    //fixme: a "list" after "select" does not work.
    @Test
    public void testMain_Select_SizeMax1()
      {  System.out.println("\ntestMain_Select_SizeMax1");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets",  "size", "max=1"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2006_09_06 - test targets",
                             "Selected 0 groups"
                             //"warning: no actions specified"//fixme: why did this not come up?
                            //,"force error"
                             );
      }

    @Test
    public void testMain_Select_SizeMax2()
      {  System.out.println("\ntestMain_Select_SizeMax2");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets",  "size", "max=2"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2006_09_06 - test targets",
                             "Selected 10 groups",
                             "warning: no actions specified"
                            //,"force error"
                            );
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
        assertOutputContains("Selected 11 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_SizeAndAlbum()
      { System.out.println("\ntestMain_Select_SizeAndAlbum");
        String[] args = {testDb, "select", "size", "min=1", "max=2",
        "album", "/2006_09_06 - Test Targets/"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 10 groups","warning: no actions specified");
      }

    @Test
    public void testMain_Select_AlbumAndSize_OrderInvariant()
      { System.out.println("\ntestMain_Select_AlbumAndSize_OrderInvariant");
        String[] args = {testDb, "select", "album", "/2006_09_06 - Test Targets/",
        "size", "min=1", "max=2"};
        GroupNormalizer.main(args);
        assertOutputContains("Selected 10 groups","warning: no actions specified");
      }


    @Test
    public void testMain_select_album__2025_2025_08_26_()
      { System.out.println("\ntestMain_select_album__2025_2025_08_26_");
        String[] args = {testDb, "select", "album" ,"/2025/2025_08_26/"};
        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums",
                             "Selected 59 groups",
                             "warning: no actions specified"
                             //,"force error"
                            );
      }

    @Test
    public void testMain_select_album2025_2025_08_27()
      { System.out.println("\ntestMain_select_album2025_2025_08_27");
        String[] args = {testDb, "select", "album" ,"/2025/2025_08_27/"};//note that "_" is an sql wild card.

        GroupNormalizer.main(args);
        assertOutputContains("found 3 albums at /2025/2025_08_27",
                             "Selected 10 groups",
                             "warning: no actions specified"
                            //,"force error"
                            );
      }

    @Test
    public void testMain_select_album__202()
      { System.out.println("\ntestMain_select_album____");
        String[] args = {testDb, "select", "album" ,"/202"};
        System.out.println("NYI");
        GroupNormalizer.main(args);
        assertOutputContains("Album path = /202",
                             "Found 32 albums at /202",
                             "Selected 293 groups"
                            // ,"force error"
                            );
      }


    // --- TagSelector Tests ---

    @Test
    public void testMain_TagSelector_Leader()//test has been validated
      { System.out.println("\ntestMain_TagSelector_Leader");
        String[] args = {testDb,"select", "album" ,"/2025/2025_08_26/", "tag", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains(		"Unified tags in 59 groups: 23 tags removed, 24 tags added, 28 images re-tagged.",
                                 "- removed 2 tags from image 732",
                                 "- removed 1 tags from image 733",
                                 "- removed 2 tags from image 734",
                                 "- removed 1 tags from image 735",
                                 "- removed 2 tags from image 736",
                                 "- removed 2 tags from image 737",
                                 "- removed 1 tags from image 738",
                                 "+ added 1 tags to image 738",
                                 "+ added 1 tags to image 747",
                                 "- removed 1 tags from image 749",
                                 "+ added 2 tags to image 750",
                                 "+ added 2 tags to image 751",
                                 "+ added 2 tags to image 752",
                                 "+ added 2 tags to image 753",
                                 "+ added 2 tags to image 754",
                                 "+ added 2 tags to image 755",
                                 "+ added 2 tags to image 756",
                                 "- removed 1 tags from image 765",
                                 "+ added 2 tags to image 775",
                                 "- removed 1 tags from image 781",
                                 "- removed 2 tags from image 786",
                                 "+ added 1 tags to image 787",
                                 "- removed 1 tags from image 788",
                                 "- removed 1 tags from image 789",
                                 "- removed 1 tags from image 790",
                                 "- removed 1 tags from image 791",
                                 "+ added 2 tags to image 792",
                                 "- removed 2 tags from image 793"
                                 //,"force error"
                             );
      }

    @Test
    public void testMain_TagSelector_Intersection() //test has been validated
      { System.out.println("\ntestMain_TagSelector_Intersection");
        String[] args = {testDb, "select", "album" ,"/2025/2025_08_26/", "tag", "intersection"};
        GroupNormalizer.main(args);
        assertOutputContains( "Unified tags in 59 groups: 45 tags removed, 0 tags added, 29 images re-tagged.",
                              "- removed 2 tags from image 732",
                              "- removed 1 tags from image 733",
                              "- removed 2 tags from image 734",
                              "- removed 1 tags from image 735",
                              "- removed 2 tags from image 736",
                              "- removed 2 tags from image 737",
                              "- removed 1 tags from image 738",
                              "- removed 1 tags from image 800",
                              "- removed 1 tags from image 809",
                              "- removed 2 tags from image 812",
                              "- removed 2 tags from image 813",
                              "- removed 2 tags from image 814",
                              "- removed 2 tags from image 815",
                              "- removed 2 tags from image 816",
                              "- removed 2 tags from image 817",
                              "- removed 2 tags from image 818",
                              "- removed 1 tags from image 765",
                              "- removed 2 tags from image 837",
                              "- removed 1 tags from image 781",
                              "- removed 2 tags from image 786",
                              "- removed 1 tags from image 849",
                              "- removed 1 tags from image 788",
                              "- removed 1 tags from image 789",
                              "- removed 1 tags from image 790",
                              "- removed 1 tags from image 791",
                              "- removed 2 tags from image 854",
                              "- removed 2 tags from image 793"
                              //,"force error"
                            );
      }
    @Test
    public void testMain_Rating_Unifier_Leader()
      { System.out.println("\ntestMain_Rating_Unifier_Leader");
        String[] args = {testDb, "select", "album" ,"/2006_09_06 - Test Targets/", "rating", "leader"};
        GroupNormalizer.main(args);
        assertOutputContains( "album path = /2006_09_06 - test targets",
                             "filtering groups to album '/2006_09_06 - test targets' and its descendants.",
                             "query: select id, relativepath from albums where relativepath like ?  ",
                             "parameters=[/2006_09_06 - test targets%]",
                             "found album 28 with path /2006_09_06 - test targets",
                             "found album 29 with path /2006_09_06 - test targets/cr2",
                             "found album 30 with path /2006_09_06 - test targets/srgb",
                             "found 3 albums at /2006_09_06 - test targets",
                             "selected 11 groups",
                             "group leader[   464] rating 0 will be used for all members",
                             "all image ratings are already 0.",
                             "group leader[   466] rating 3 will be used for all members",
                             "replace rating of image 491 from 0 to 3",
                             "replace rating of image 465 from 1 to 3",
                             "replace rating of image 492 from 5 to 3",
                             "replaced 3 images with rating 3",

                             "group leader[   458] rating 0 will be used for all members",
                             "all image ratings are already 0.",
                             "group leader[   474] rating 1 will be used for all members",
                             "replace rating of image 493 from 2 to 1",
                             "replaced 1 images with rating 1",
                             "group leader[   459] rating 0 will be used for all members",
                             "all image ratings are already 0.",
                             "group leader[   475] rating 2 will be used for all members",
                             "all image ratings are already 2.",
                             "group leader[   460] rating 0 will be used for all members",
                             "all image ratings are already 0.",
                             "group leader[   461] rating 0 will be used for all members",
                             "all image ratings are already 0.",
                             "group leader[   462] rating 0 will be used for all members",
                             "all image ratings are already 0.",
                             "group leader[   463] rating 0 will be used for all members",
                             "all image ratings are already 0."
                            //,"force error"
                            );
      }

    @Test
    public void testMain_Rating_Unifier_Lowest()
      {
        System.out.println("\ntestMain_Rating_Unifier_Lowest");
        String[] args = {testDb,
                          "select", "album", "/2006_09_06 - Test Targets/", "rating", "lowest"};
        GroupNormalizer.main(args);
        assertOutputContains("album path = /2006_09_06 - test targets",
                             "filtering groups to album '/2006_09_06 - test targets' and its descendants.",
                             "query: select id, relativepath from albums where relativepath like ?  ",
                             "parameters=[/2006_09_06 - test targets%]",
                             "found album 28 with path /2006_09_06 - test targets",
                             "found album 29 with path /2006_09_06 - test targets/cr2",
                             "found album 30 with path /2006_09_06 - test targets/srgb",
                             "found 3 albums at /2006_09_06 - test targets",
                             "selected 11 groups",
                             "group[   464] lowest rating is 0",
                             "all image ratings are already 0.",
                             "group[   466] lowest rating is 0",
                             "replace rating of image 465 from 1 to 0",
                             "replace rating of image 466 from 3 to 0",
                             "replace rating of image 492 from 5 to 0",
                             "replaced 3 images with rating 0",
//                             "group[   483] lowest rating is 1",
//                             "replace rating of image 483 from 2 to 1",
//                             "replaced 1 images with rating 1",
                             "group[   458] lowest rating is 0",
                             "all image ratings are already 0.",
                             "group[   474] lowest rating is 1",
                             "replace rating of image 493 from 2 to 1",
                             "replaced 1 images with rating 1",
                             "group[   459] lowest rating is 0",
                             "all image ratings are already 0.",
                             "group[   475] lowest rating is 2",
                             "all image ratings are already 2.",
                             "group[   460] lowest rating is 0",
                             "all image ratings are already 0.",
                             "group[   461] lowest rating is 0",
                             "all image ratings are already 0.",
                             "group[   462] lowest rating is 0",
                             "all image ratings are already 0.",
                             "group[   463] lowest rating is 0",
                             "all image ratings are already 0."
                             //,"force error"
                            );
      }

    @Test
    public void testMain_Rating_Unifier_highest()
      {
        System.out.println("\ntestMain_Rating_Unifier_highest");
        String[] args = {testDb,
        "select", "album", "/2006_09_06 - Test Targets/", "rating", "highest"};
        GroupNormalizer.main(args);
        assertOutputContains("album path = /2006_09_06 - test targets",
                             "filtering groups to album '/2006_09_06 - test targets' and its descendants.",
                             "query: select id, relativepath from albums where relativepath like ?  ",
                             "parameters=[/2006_09_06 - test targets%]",
                             "found album 28 with path /2006_09_06 - test targets",
                             "found album 29 with path /2006_09_06 - test targets/cr2",
                             "found album 30 with path /2006_09_06 - test targets/srgb",
                             "found 3 albums at /2006_09_06 - test targets",
                             "selected 11 groups",
                             "group[   464] highest rating is 0",
                             "all image ratings are already 0.",
                             "group[   466] highest rating is 5",
                             "replace rating of image 491 from 0 to 5",
                             "replace rating of image 465 from 1 to 5",
                             "replace rating of image 466 from 3 to 5",
                             "replaced 3 images with rating 5",
//                             "group[   483] highest rating is 2",
//                             "replace rating of image 495 from 1 to 2",
//                             "replaced 1 images with rating 2",
                             "group[   458] highest rating is 0",
                             "all image ratings are already 0.",
                             "group[   474] highest rating is 2",
                             "replace rating of image 474 from 1 to 2",
                             "replaced 1 images with rating 2",
                             "group[   459] highest rating is 0",
                             "all image ratings are already 0.",
                             "group[   475] highest rating is 2",
                             "all image ratings are already 2.",
                             "group[   460] highest rating is 0",
                             "all image ratings are already 0.",
                             "group[   461] highest rating is 0",
                             "all image ratings are already 0.",
                             "group[   462] highest rating is 0",
                             "all image ratings are already 0.",
                             "group[   463] highest rating is 0",
                             "all image ratings are already 0."
                            // ,"force error"
                             );
      }

    @Test
    public void testMain_TagSelector_Union()//validated
      { System.out.println("\ntestMain_TagSelector_Union");
        String[] args = {testDb, "tag", "union"};
        GroupNormalizer.main(args);
        assertOutputContains(		"Unified tags in 336 groups: 0 tags removed, 83 tags added, 41 images re-tagged.",
                                 "+ added 4 tags to image 37",
                                 "+ added 4 tags to image 38",
                                 "+ added 4 tags to image 39",
                                 "+ added 4 tags to image 40",
                                 "+ added 4 tags to image 41",
                                 "+ added 4 tags to image 42",
                                 "+ added 4 tags to image 43",
                                 "+ added 2 tags to image 13",
                                 "+ added 2 tags to image 14",
                                 "+ added 2 tags to image 15",
                                 "+ added 2 tags to image 16",
                                 "+ added 2 tags to image 794",
                                 "+ added 1 tags to image 795",
                                 "+ added 2 tags to image 796",
                                 "+ added 1 tags to image 797",
                                 "+ added 2 tags to image 798",
                                 "+ added 2 tags to image 799",
                                 "+ added 1 tags to image 738",
                                 "+ added 1 tags to image 800",
                                 "+ added 1 tags to image 747",
                                 "+ added 2 tags to image 751",
                                 "+ added 2 tags to image 752",
                                 "+ added 2 tags to image 753",
                                 "+ added 2 tags to image 754",
                                 "+ added 2 tags to image 755",
                                 "+ added 2 tags to image 756",
                                 "+ added 1 tags to image 827",
                                 "+ added 2 tags to image 775",
                                 "+ added 1 tags to image 843",
                                 "+ added 2 tags to image 848",
                                 "+ added 1 tags to image 787",
                                 "+ added 1 tags to image 850",
                                 "+ added 1 tags to image 851",
                                 "+ added 1 tags to image 852",
                                 "+ added 1 tags to image 853",
                                 "+ added 2 tags to image 792",
                                 "+ added 2 tags to image 855"
                                  //,"force error"
                                 );
      }

    // --- LabelSelector Tests ---
    @Disabled ("NYI")
    @Test
    public void testMain_LabelSelector_Leader()
      {
        System.out.println("\ntestMain_LabelSelector_Leader");
        String[] args = {testDb, "label", "leader"};
        System.out.println("NYI");
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups",//fixme NYI
                             "NYI");
      }
    @Disabled ("NYI")
    @Test
    public void testMain_LabelSelector_Intersection()
      {
        System.out.println("\ntestMain_LabelSelector_Intersection");
        String[] args = {testDb, "label", "intersection"};
        System.out.println("NYI");
        GroupNormalizer.main(args);
        assertOutputContains("Selected 13 groups",//fixme NYI
                             "NYI");
      }

    @Disabled ("NYI")
    @Test
    public void testMain_LabelSelector_Union()
      {
        System.out.println("\ntestMain_LabelSelector_Union");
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
        assertOutputContains("Usage: java -jar GroupNormalizer.jar <db_path> {select <selectors>...}{<action> [qualifiers...]}");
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
