/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * DuplicateNameFinder is a tool that recursively searches a directory for files
 * that share the same name and extension, and identifies those that exist in
 * multiple directories.
 */
public class DuplicateNameFinder
  {
    private static String skipExtensions = ".xmp,.txt,.info,.tmp,.db".toLowerCase(Locale.ROOT);

    private static String order = "unspecified";
    public static void main(String[] args)
      { if (args.length < 1)
          { System.err.println("Usage: java com.koulomzin.libdigikamtools.DuplicateNameFinder " +
                               "<root_directory> {skip=<extensionList>}{by=<name|directory>}");
            System.exit(1);
          }

        Path rootPath = Paths.get(args[0]);
        if (!Files.exists(rootPath) || !Files.isDirectory(rootPath))
          { System.err.println("Error: Specified path is not a valid directory: " + args[0]);
            System.exit(1);
          }
        for (int i = 1; i < args.length; i++)
          { if (args[i].startsWith("skip="))
              { skipExtensions = args[i].substring(5);
              }
            if (args[i].startsWith("by="))
              { order = args[i].substring(3).toLowerCase(Locale.ROOT);
              }
          }

       System.out.println("Scanning directory : " + rootPath.toAbsolutePath());
       System.out.println("Skipping extensions: " + skipExtensions);
       System.out.println("Presenting by      : " + order);



        try
          { Map<String, Set<String>> fileMap = DuplicateNameFinder.findDuplicates(rootPath);
            if (order.startsWith("n"))//by name
              { printDupsByFileName(fileMap);
              }
            else
            if (order.startsWith("d"))// by dir
              {printDupsByDirectoryName(fileMap);
              }
            else printDuplicates(fileMap);

          } catch (IOException e)
          { System.err.println("Error during directory traversal: " + e.getMessage());
            e.printStackTrace();
          }
      }

    /**
     * Traverses the directory structure and maps filenames to the sets of directories they 
     * reside in.
     */
    public
    static Map<String, Set<String>> findDuplicates(Path rootPath) throws IOException
      { final Map<String, Set<String>> fileMap = new HashMap<>();

        Files.walkFileTree(rootPath, new SimpleFileVisitor<>()
          {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
              {
                if (dir.getFileName() != null && dir.getFileName().toString().startsWith("."))
                  {
                    return FileVisitResult.SKIP_SUBTREE;
                  }
                return FileVisitResult.CONTINUE;
              }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
              {
                if (attrs.isRegularFile())
                  {
                    String fileName = file.getFileName().toString().trim();
                    if (fileName.startsWith("."))
                      {
                        return FileVisitResult.CONTINUE;
                      }
                    //get file extension
                    String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
                    //continue if extension in skip list
                    if (skipExtensions.contains(extension))
                      {
                        return FileVisitResult.CONTINUE;
                      }
                    String directory = file.getParent().toAbsolutePath().toString();
                    fileMap.computeIfAbsent(fileName, k->new HashSet<>()).add(directory);
                  }
                return FileVisitResult.CONTINUE;
              }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc)
              {
                System.err.println("Failed to access file: " + file + " (" + exc.getMessage() +
                                   ")");
                return FileVisitResult.CONTINUE;
              }
          });

        return fileMap;
      }

    /**
     * Iterates through the map and prints entries where a filename is associated with more than 
     * one directory.
     */
    public static void printDuplicates(Map<String, Set<String>> fileMap)
      { // Using TreeMap to sort output by filename for better readability
        Map<String, Set<String>> sortedMap       = new TreeMap<>(fileMap);
        boolean                  foundDuplicates = false;

        for (Map.Entry<String, Set<String>> entry : sortedMap.entrySet())
          { String      fileName    = entry.getKey();
            Set<String> directories = entry.getValue();

            if (directories.size() > 1)
              { foundDuplicates = true;
                System.out.println("\nDuplicate found: " + fileName);
                System.out.println("Found in " + directories.size() + " locations:");
                for (String dir : directories)
                  { System.out.println("  " + dir);
                  }
              }
          }

        if (!foundDuplicates)
          { System.out.println("No duplicate filenames found.");
          }
      }

    public static void printDupsByDirectoryName(Map<String, Set<String>> duplicates)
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
              { System.out.printf("%s%n", dir);
              }
            //print filenames shared
            for (String fileName : entry.getValue())
              { System.out.printf("%20s%n", fileName);
              }
          }
      }

    private static void printDupsByFileName(Map<String, Set<String>> duplicates)
      { int duplicatedNames = 0;
        int totalNames = 0;
        Map<String, Set<String>> sortedMap       = new TreeMap<>(duplicates);
        for (Map.Entry<String, Set<String>> entry : sortedMap.entrySet())
          { totalNames++;
            if (entry.getValue().size() > 1)
              { duplicatedNames++;
                boolean firstTime = true;
                for (String dir : entry.getValue())
                  { if (firstTime)
                      { System.out.printf("%20s %s%n",
                                          entry.getKey(), dir);
                      }
                    else
                      { System.out.printf("%20s %s%n",
                                          "", dir);
                      }
                  firstTime = false;
                  }
              }
          }
        System.out.println("Found " + duplicatedNames + " duplicated names among "+totalNames+" names");
      }

  }
