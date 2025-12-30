/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.koulomzin.libdigikamtools.DuplicateNameFinder.printDuplicates;
import static org.junit.jupiter.api.Assertions.*;

class DuplicateNameFinderTest
  {

    @TempDir
    Path tempDir;

    @Test
    void testFindDuplicates() throws IOException
      {
        // Create directory structure
        // root/
        //   dir1/
        //     file1.txt
        //     file2.txt
        //   dir2/
        //     file1.txt
        //   .hidden/
        //     file1.txt

        Path dir1      = Files.createDirectory(tempDir.resolve("dir1"));
        Path dir2      = Files.createDirectory(tempDir.resolve("dir2"));
        Path hiddenDir = Files.createDirectory(tempDir.resolve(".hidden"));

        Files.createFile(dir1.resolve("file1.txt"));
        Files.createFile(dir1.resolve("file2.txt"));
        Files.createFile(dir2.resolve("file1.txt"));
        Files.createFile(hiddenDir.resolve("file1.txt"));

        Map<String, Set<String>> duplicates = DuplicateNameFinder.findDuplicates(tempDir);
        printResult(duplicates);
        // Check file1.txt: found in dir1 and dir2
        assertTrue(duplicates.containsKey("file1.txt"));
        assertEquals(2, duplicates.get("file1.txt").size());
        assertTrue(duplicates.get("file1.txt").contains(dir1.toAbsolutePath().toString()));
        assertTrue(duplicates.get("file1.txt").contains(dir2.toAbsolutePath().toString()));

        // Check file2.txt: found only in dir1
        assertTrue(duplicates.containsKey("file2.txt"));
        assertEquals(1, duplicates.get("file2.txt").size());

        // Check that .hidden directory was skipped
        assertFalse(duplicates.get("file1.txt").contains(hiddenDir.toAbsolutePath().toString()));
      }

    @Test
    void testEmptyDirectory() throws IOException
      {
        Map<String, Set<String>> namePaths = DuplicateNameFinder.findDuplicates(tempDir);
        assertTrue(namePaths.isEmpty());
      }
    
    @Test
    void test2002() throws IOException
      {
        Path path = Paths.get("\\\\Bridge\\media\\Photo\\2002");
        Map<String, Set<String>> namePaths = DuplicateNameFinder.findDuplicates(path);
        printDupsByDirectoryName(namePaths);
        System.out.println("=================================================================");
        printDupsByFileName(namePaths);
        System.out.println("=================================================================");
        printDuplicates(namePaths);
      }


    @Test
    void testPhoto() throws IOException
      {
        Path path = Paths.get("\\\\Bridge\\media\\Photo");
        Map<String, Set<String>> namePaths = DuplicateNameFinder.findDuplicates(path);
        printDupsByDirectoryName(namePaths);
      }

    @Test
    void testMain_Photo_2002() throws IOException
      { String[] args = {"\\\\Bridge\\media\\Photo\\2002"};
        DuplicateNameFinder.main(args);
      }

    @Test
    void testMain_Photo_2002_by_name() throws IOException
      {
        String[] args = {"\\\\Bridge\\media\\Photo\\2002", "by=name"};
        DuplicateNameFinder.main(args);
      };

    @Test
    void testMain_Photo_2002_by_dir() throws IOException
      {
        String[] args = {"\\\\Bridge\\media\\Photo\\2002", "by=dir"};
        DuplicateNameFinder.main(args);
      };

    private void printResult(Map<String, Set<String>> duplicates)
      { for (Map.Entry<String, Set<String>> entry : duplicates.entrySet())
        { System.out.println(entry.getKey() + ": " + entry.getValue());
        }
      }
    private void printDupsByFileName(Map<String, Set<String>> duplicates)
      { int duplicatedNames = 0;
        int totalNames = 0;
        for (Map.Entry<String, Set<String>> entry : duplicates.entrySet())
        { totalNames++;
          if (entry.getValue().size() > 1)

          { duplicatedNames++;
            boolean firstTime = true;
            for (String dir : entry.getValue())
            { if (firstTime)
                System.out.println(String.format("%20s %s",
                                               entry.getKey() ,dir));
              else
                System.out.println(String.format("%20s %s",
                                                 "",dir));
              firstTime = false;
            }
          }
        }
        System.out.println("Found " + duplicatedNames + " duplicated names among "+totalNames+" names");
      }
    private void printDupsByDirectoryName(Map<String, Set<String>> duplicates)
      { int duplicatedNames = 0;
        int                                     totalNames = 0;
        HashMap<Set<String>, Set<String>> pathMap    = new HashMap<>();
        //pathMap: key is te set of directories, value is the list of filenames shared by those directiries.
        for (Map.Entry<String, Set<String>> entry : duplicates.entrySet())
          { String fileName = entry.getKey();
            Set<String> dirs = entry.getValue();
            if (dirs.size() > 1)
              { //key is set of directories, value is set of filenames share by those directories.
                pathMap.computeIfAbsent(dirs, k -> new HashSet<>()).add(fileName);
                duplicatedNames++;
              }
            totalNames++;
 //           duplicates.remove(fileName);

          }
        for (Map.Entry<Set<String>,Set<String>> entry : pathMap.entrySet())
          { //print each directory
            for (String dir : entry.getKey())
                  { System.out.println(String.format("%s", dir));
                  }
            //print filenames shared
            for (String fileName : entry.getValue())
              { System.out.println(String.format("%20s", fileName));
              }
          }
      }



  }


