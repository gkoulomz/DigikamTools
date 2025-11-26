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
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains("[dbpath='/db/path/',  [select: [null , album: [/album/path] ]] , [actionclause:[[null], [null], [null], [null], [no action]]]]");
        output(resultString);
      }

    @Test
    public void testCommand_path_select_album()
      { String[] args = {"/db/path/","select","album","/album/path","count"};
        String          resultMustContain = "[dbpath='/db/path/',  [select: [null , album: [/album/path] ]] , [actionclause:[[null], [null], [null], [count ], [null]]]]";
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
        String resultMustContain
                      = "[dbpath='/db/path/',  [select: [size: [min=10,max=20] , null]] , [actionclause:[[null], [null], [null], [null], [no action]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain,
                              resultString);
      }

    @Test
    public void testCommand_path_select_size_min_max()
      { String[] args = {"/db/path/", "select", "size", "min=10", "max=20"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=10,max=20] , null]] , [actionclause:[[null], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }


    @Test
    public void testCommand_path_select_size_min()
      { String[] args = {"/db/path/", "select", "size", "min=10", "none"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=10,max=2147483647] , null]] , [actionclause:[[null], [null], [null], [null], [no action]]]]";

        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }


    @Test
    public void testCommand_path_select_size_max()
      { String[] args = {"/db/path/", "select", "size", "max=10"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=10] , null]] , [actionclause:[[null], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_album_size_max_min()
      { String[] args = {"/db/path/", "select","album", "/album/path", "size", "max=10", "min=0"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=10] , album: [/album/path] ]] , [actionclause:[[null], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_size_max_min_album()
      { String[] args = {"/db/path/", "select", "size", "max=10", "min=0","album", "/album/path"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=10] , album: [/album/path] ]] , [actionclause:[[null], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_size_min_leader_oldest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "age=oldest"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[leaderelectedby= [[age=oldest][null][null]]], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_size_min_leader_newest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "age=newest"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[leaderelectedby= [[age=newest][null][null]]], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain,
                              resultString);
      }

    @Test
    public void testCommand_path_select_size_min_leader_largest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "size=largest"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[leaderelectedby= [[null][size=largest][null]]], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_size_min_leader_smallest()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "size=smallest"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[leaderelectedby= [[null][size=smallest][null]]], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain,
                              resultString);
      }

    @Test
    public void testCommand_path_select_size_min_leader_extension()
      { String[] args = {"/db/path/", "select", "size", "min=0", "leader", "extension=.cr2,.jpg"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[leaderelectedby= [[null][null][extension= '.cr2,.jpg']]], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_size_min_tagUnify_leader()
      { String[] args = {"/db/path/", "select", "size", "min=0", "tag", "leader"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[null], [tagsunifiedby=leadertags], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_select_size_min_tagUnify_intersection()
      { String[] args = {"/db/path/", "select", "size", "min=0", "tag", "int"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[null], [tagsunifiedby=intersection], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }
    @Test
    public void testCommand_path_select_size_min_tagUnify_union()
      { String[] args = {"/db/path/", "select", "size", "min=0", "tag", "uni"};
        String resultMustContain
        = "[dbpath='/db/path/',  [select: [size: [min=0,max=2147483647] , null]] , [actionclause:[[null], [tagsunifiedby=union], [null], [null], [null]]]]" ;
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
      }

    @Test
    public void testCommand_path_leader_smallest() // TODO: fails since no select.  Perhaps this should be allowed, i.e. do entire collection.
      { String[] args = {"/db/path/", "leader", "size=smallest"};
        String resultMustContain
        = "[dbpath='/db/path/',  [null] , [actionclause:[[leaderelectedby= [[null][size=smallest][null]]], [null], [null], [null], [null]]]]";
        ParsedArguments result       = (new RecursiveParser()).parse(args);
        String          resultString = result.toString();
        System.out.println(resultString);
        assertOutputContains( resultMustContain);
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

  }