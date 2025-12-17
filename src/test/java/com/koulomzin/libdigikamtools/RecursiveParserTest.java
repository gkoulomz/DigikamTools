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
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class RecursiveParserTest
  {

    @Test
    public void testCommand_path_select_album_path_none()
      { String[]        args         = {"/db/path/","select","album","/album/path","none"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains("[dbpath='/db/path/'",
                              "[actionclause:[[null], [null], [null], [null], [null], [null]]]");
      }

    @Test
    public void testCommand_path_select_album_path_null()
      { String[]        args         = {"/db/path/","select","album","/album/path"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains("[dbpath='/db/path/'",
                             "[actionclause:[[null], [null], [null], [null], [null], [null]]]");
      }
    @Test
    public void testCommand_path_select_album()
      { String[] args = {"/db/path/","select","album","/album/path","count"};
        String          resultMustContain =
        "[dbpath='/db/path/',  [select: [null , album: [/album/path] ]] , [actionclause:[[null], [null], [null], [null], [count groups], [null]]]]";
        ParsedArguments result ;
        String          resultString = null;
        try { result = (new RecursiveParser()).parse(args);
              if (result != null)
               { resultString = result.toString();
                 System.out.println(resultString);
                 assertOutputContains(resultMustContain);
               }
            }
        catch (IllegalArgumentException e)
          {System.err.println(e.getMessage());
            assertOutputContains("Argll does not contain the required 1 items");
          }
       }
    @Test
    public void testCommand_path_select_size_min_max_none()
      { String[] args = {"/db/path/", "select", "size", "min=10", "max=20", "none"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "[size: [min=10,max=20]");
      }

    @Test
    public void testCommand_path_select_size_min_max()
      { String[] args = {"/db/path/", "select", "size", "min=10", "max=20"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "/db/path/","[size: [min=10,max=20]");
      }


    @Test
    public void testCommand_path_select_size_min()
      { String[] args = {"/db/path/", "select", "size", "min=10", "none"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[select: [size: [min=10,max=2147483647]"
                            );
      }


    @Test
    public void testCommand_path_select_size_max()
      { String[] args = {"/db/path/", "select", "size", "max=10"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "[dbpath='/db/path/'",
                              "[select: [size: [min=0,max=10]",
                              "[actionclause:[[null], [null], [null], [null], [null], [null]]]");
      }

    @Test
    public void testCommand_path_select_album_size_max_min()
      { String[] args = {"/db/path/", "select","album", "/album/path", "size", "max=10", "min=0"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'","[select: [size: [min=0,max=10]","album: [/album/path]","");
      }

    @Test
    public void testCommand_path_select_size_max_min_album()
      { String[] args = {"/db/path/", "select", "size", "max=10", "min=0","album", "/album/path"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "[dbpath='/db/path/'","select: [size: [min=0,max=10]","album: [/album/path]");
      }

    @Test
    public void testCommand_path_select_size_min_leader_oldest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "age=oldest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains("dbpath='/db/path/'",
                             "[size: [min=0,max=2147483647]",
                             "actionclause:[[leaderelectedby= [[age=oldest]");
      }

    @Test
    public void testCommand_path_select_size_min_leader_newest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "age=newest"};
        System.out.println((new RecursiveParser()).parse(args).toString());
        assertOutputContains( "dbpath='/db/path/'","select: [size: [min=0,max=2147483647]","","");
      }

    @Test
    public void testCommand_path_select_size_min_leader_largest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "size=largest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "size: [min=0,max=2147483647]",
                              "actionclause:[[leaderelectedby= [[null][size=largest][null]]]");
      }

    @Test
    public void testCommand_path_select_size_min_leader_smallest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "size=smallest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "size: [min=0,max=2147483647]",
                              "[actionclause:[[leaderelectedby= [[null][size=smallest][null]]]");
      }

    @Test
    public void testCommand_path_select_size_min_leader_extension()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "extension=.cr2,.jpg"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "[size: [min=0,max=2147483647]",
                              "actionclause:[[leaderelectedby= [[null][null][extension= '.cr2,.jpg']]",
                              "dbpath='/db/path/'");
      }

    @Test
    public void testCommand_path_select_size_min_tagUnify_leader()
      { String[] args = {"/db/path/", "select", "size", "min=0", "tag", "leader"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "select: [size: [min=0,max=2147483647] , album: [] ]]",
                              "dbpath='/db/path/'",
                              "[actionclause:[[null], [tagsunifiedby=leader], [null], [null], [null], [null]]]");
      }

    @Test
    public void testCommand_path_select_size_min_tagUnify_intersection()
      { String[] args = {"/db/path/", "select", "size", "min=0", "tag", "int"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains("[dbpath='/db/path/'",
                             "size: [min=0,max=2147483647",
                             "album: []",
                             "tagsunifiedby=intersection"
                            );
      }
    @Test
    public void testCommand_path_select_size_min_tagUnify_union()
      { String[] args = {"/db/path/", "select", "size", "min=0", "tag", "uni"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[min=0,max=2147483647]",
                              "actionclause:[[null], [tagsunifiedby=union]",
                              ""
                              );
      }

    @Test
    public void testCommand_path_leader_smallest()
      { String[] args = {"/db/path/", "leader", "size=smallest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[leaderelectedby= [[null][size=smallest][null]]]",
                              "",
                              ""
                            );
      }

    @Test
    public void testCommand_path_leader_largest()
    { String[] args = {"/db/path/", "leader", "size=largest"};
      System.out.println(((new RecursiveParser()).parse(args)).toString());
      assertOutputContains( "dbpath='/db/path/'",
                            "[actionclause:[[leaderelectedby= [[null][size=largest][null]]]",
                            "",
                            ""
                          );
    }

    @Test
    public void testCommand_path_leader_oldest()
      { String[] args = {"/db/path/", "leader", "age=oldest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[leaderelectedby= [[age=oldest][null][null]]]",
                              "",
                              ""
                            );
      }


    @Test
    public void testCommand_path_leader_newest()
      { String[] args = {"/db/path/", "leader", "age=newest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[leaderelectedby= [[age=newest][null][null]]]",
                              "",
                              ""
                            );
      }

    @Test
    public void testCommand_path_tag_leader()
      { String[] args = {"/db/path/", "tag", "leader"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[null], [tagsunifiedby=leader]",
                              "",
                              ""
                            );
      }

    @Test
    public void testCommand_path_tag_intersection()
      { String[] args = {"/db/path/", "tag", "int"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[null], [tagsunifiedby=intersection]",
                              "",
                              ""
                            );
      }

    @Test
    public void testCommand_path_tag_union()
      { String[] args = {"/db/path/", "tag", "union"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[null], [tagsunifiedby=union]",
                              "",
                              ""
                            );
      }

    @Test
    public void testCommand_path_rating_leader()
      { String[] args = {"/db/path/", "rating", "leader"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[null], [null], [ratingsunifiedby=leaderrating]"
                             // ,"force error"
                            );
      }

    @Test
    public void testCommand_path_rating_low()
      { String[] args = {"/db/path/", "rat", "lowest"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[null], [null], [ratingsunifiedby=lowest]"
                            );
      }

    @Test
    public void testCommand_path_rating_hi()
      { String[] args = {"/db/path/", "rating", "hig"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[actionclause:[[null], [null], [ratingsunifiedby=highest]"
                              //,"force error"
                            );
      }
    @Test
    public void testCommand_select_size_min0_none()
      { String[] args = {"/db/path/",  "select", "size","min=0","none"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'",
                              "[select: [size: [min=0,max=2147483647] , album: [] ]]"
                            );
      }

    @Test
    public void testCommand_path_leader_smallestNoEq() // This is an illegal argument list
    { String[] args = {"/db/path/", "leader", "size","smallest"};
      try {System.out.println(((new RecursiveParser()).parse(args)).toString());}
      catch (IllegalArgumentException e){System.out.println(e.getMessage());};
      assertOutputContains( "Size without =xxxx",
                            ""
                          );
    }

    @Test
    public void testCommand_list()
      { String[] args = {"/db/path/","list"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'","List Groups");
      }

    @Test
    public void testCommand_countt()
      { String[] args = {"/db/path/","Count"};
        System.out.println(((new RecursiveParser()).parse(args)).toString());
        assertOutputContains( "dbpath='/db/path/'","Count Groups");
      }

    /// /////////////////////////////////////////////////////////////////////////
/// Support for testing
///
    private final ByteArrayOutputStream   outContent  = new ByteArrayOutputStream();
    private static final    PrintStream   originalOut = System.out;
    private static final    PrintStream   originalErr = System.err;
    private static final    PrintStream   CONSOLE = System.out;
    private static final boolean runningJunit = isJUnit5Test();


    /**
     * Helper method to check if the code is being run by a JUnit test.
     *
     * @return true if running under JUnit, false otherwise.
     */
    protected  static boolean isJUnit5Test()
      { try
          { Class.forName("org.junit.jupiter.api.Test");
            return true;
          } catch (ClassNotFoundException e)
          { return false;
          }
      }


    @BeforeAll
    public static void setUpClass()
      { try { Class.forName("com.koulomzin.libdigikamtools.RecursiveParser");
            }
        catch (ClassNotFoundException e)
          { e.printStackTrace();
          }
      }
    @BeforeEach
    public void setUpStreams()
      { System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(outContent));
      }

    // FIX 5: Replaced @After (JUnit 4) with @AfterEach (JUnit 5)
    @AfterEach
    public void restoreStreams()
      { System.setOut(originalOut);
        System.setErr(originalErr);
      }
    /**
     * when in Junit, will print into both the captured Junit stream, as well as to the console
     * When not in Junit, will only print to the console.
     *
     * @param text The text to be printed.
     */
    protected static void output(String text)
      { System.out.println(text);  //goes to Junit when under Junit, stdout otherwise.
        if (runningJunit)
          { CONSOLE.println(text); //Always goes to stdout
          }
      }

    private void assertOutputContains(String... substrings)
      {
        String output = outContent.toString().toLowerCase();
        for (String substring : substrings)
          { substring = substring.toLowerCase();
            assertTrue(output.contains(substring),
                       "\nOutput=[[" + output + "]]   \n   was expected to contain:[[" + substring + "]]\n");
          }
      }
    private void assertOutputContainsArray(String[] substrings)
      { String output = outContent.toString().toLowerCase();
        for (String substring : substrings)
          { substring = substring.toLowerCase();
            assertTrue(output.contains(substring),
                       "\nOutput=[[" + output + "]]   \n   was expected to contain:[[" + substring + "]]\n");
          }
      }


  }