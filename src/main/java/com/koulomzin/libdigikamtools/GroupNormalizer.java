package com.koulomzin.libdigikamtools;

import java.io.PrintStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * This class provides methods to normalize groups of images in a Digikam database.
 * It can be used as a library or as a command-line tool.
 */
public class GroupNormalizer
  { 
    private static final PrintStream CONSOLE = System.out;
    private static final boolean runningJunit = isJUnitTest();

    /**
     * Helper method to check if the code is being run by a JUnit test.
     *
     * @return true if running under JUnit, false otherwise.
     */
    private static boolean isJUnitTest()
      {
        try
          {
            Class.forName("org.junit.Test");
            return true;
          } catch (ClassNotFoundException e)
          {
            return false;
          }
      }
    /** when in Junit, will print into both the captured Junit stream, as well as to the console
     *  When not in Junit, will only print to the console.
     * @param text
     */
    private static void output(String text)
      { System.out.println(text);  //goes to Junit when under Junit, stdout otherwise.
        if (runningJunit)
          { CONSOLE.println(text); //Always goes to stdout
          }
      }
    private final Connection connection;

    /**
     * Establishes a connection to the Digikam database.
     *
     * @param dbPath The path to the digikam database file e.g. digikam4.db.
     */
    public GroupNormalizer(String dbPath) throws SQLException
      {
        String dbUrl = "jdbc:sqlite://" + dbPath;
        connection = DriverManager.getConnection(dbUrl);
      }

    /**
     * Disconnects from the database.
     */
    public void disconnect() throws SQLException
      {
        if (connection != null && !connection.isClosed())
          {
            connection.close();
          }
      }

    /**
     * Fetches all image groups from the database, organizing them by their group leader.
     *
     * @return A map where the key is the group leader's ID and the value is a list of all member
     * IDs (including the leader).
     */
    @SuppressWarnings ("unused")
    public Map<Integer, List<Integer>> getGroups() throws SQLException
      {
        Map<Integer, List<Integer>> groups = new HashMap<>();
        // Query ImageRelations for all group relations (type=2)
        String query = "SELECT subject, object FROM ImageRelations WHERE type = 2";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(query))
          {
            while (rs.next())
              {
                int subject = rs.getInt("subject");
                int object  = rs.getInt("object");
                // Group members by their leader (the 'object')
                groups.computeIfAbsent(object, k->new ArrayList<>()).add(subject);
              }
          }

        // Add the leader itself to each group list to have a complete list of members.
        for (Map.Entry<Integer, List<Integer>> entry : groups.entrySet())
          {
            entry.getValue().add(entry.getKey());
          }

        return groups;
      }

    /**
     * Retrieves the creation date for a specific image.
     *
     * @param imageId The ID of the image.
     * @return The creation date as a Unix timestamp, or -1 if not found.
     */
    public long getImageCreationDate(int imageId) throws SQLException
      {
        String query = "SELECT creationDate FROM ImageInformation WHERE imageId = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query))
          {
            stmt.setInt(1, imageId);
            try (ResultSet rs = stmt.executeQuery())
              {
                if (rs.next())
                  {
                    return rs.getLong("creationDate");
                  }
              }
          }
        return -1;
      }

    /**
     * A simple data class to hold essential image information.
     */
    private static class ImageInfo
      {
        final int    id;
        final String name;
        final long   size;

        ImageInfo(int id, String name, long size)
          {
            this.id = id;
            this.name = name;
            this.size = size;
          }
      }

    /**
     * Retrieves the name and file size for a specific image.
     *
     * @param imageId The ID of the image.
     * @return An ImageInfo object, or null if not found.
     */
    ImageInfo getImageInfo(int imageId) throws SQLException
      {
        String query = "SELECT name, fileSize FROM Images WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query))
          {
            pstmt.setInt(1, imageId);
            try (ResultSet rs = pstmt.executeQuery())
              {
                if (rs.next())
                  {
                    String name = rs.getString("name");
                    long   size = rs.getLong("fileSize");
                    return new ImageInfo(imageId, name, size);
                  }
              }
          }
        return null;
      }

    /**
     * Determines the new group leader based on the image creation date.
     * Corresponds to specification criterion 'a'.
     *
     * @param group  A list of image IDs in the group.
     * @param oldest If true, find the oldest image; otherwise, find the newest.
     * @return The ID of the new leader.
     */
    @SuppressWarnings ("unused")
    public int getNewLeaderByDate(List<Integer> group, boolean oldest) throws SQLException
      {
        int  newLeader    = -1;
        long extremumDate = oldest ? Long.MAX_VALUE : Long.MIN_VALUE;

        for (int imageId : group)
          {
            long creationDate = getImageCreationDate(imageId);
            if (creationDate != -1)
              {
                if (oldest ? creationDate < extremumDate : creationDate > extremumDate)
                  {
                    extremumDate = creationDate;
                    newLeader = imageId;
                  }
              }
          }
        return newLeader;
      }

    /**
     * Determines the new group leader based on the image file size.
     * Corresponds to specification criterion 'b'.
     *
     * @param group   A list of image IDs in the group.
     * @param largest If true, find the largest image; otherwise, find the smallest.
     * @return The ID of the new leader.
     */
    @SuppressWarnings ("unused")
    public int getNewLeaderByFileSize(List<Integer> group, boolean largest) throws SQLException
      {
        int  newLeader    = -1;
        long extremumSize = largest ? -1 : Long.MAX_VALUE;

        for (int imageId : group)
          {
            ImageInfo info = getImageInfo(imageId);
            if (info != null)
              {
                if (largest ? info.size > extremumSize : info.size < extremumSize)
                  {
                    extremumSize = info.size;
                    newLeader = imageId;
                  }
              }
          }
        return newLeader;
      }

    /**
     * Determines the new group leader based on file extension precedence.
     * Corresponds to specification criterion 'c'.
     *
     * @param group               A list of image IDs in the group.
     * @param extensionPrecedence A list of extensions in order of precedence.
     * @return The ID of the new leader.
     */
    @SuppressWarnings ("unused")
    public int getNewLeaderByExtension(List<Integer> group, List<String> extensionPrecedence) throws SQLException
      {
        int newLeader      = -1;
        int bestPrecedence = Integer.MAX_VALUE;

        for (int imageId : group)
          {
            ImageInfo info = getImageInfo(imageId);
            if (info != null)
              {
                String extension  = getFileExtension(info.name);
                int    precedence = extensionPrecedence.indexOf(extension.toLowerCase());
                if (precedence == -1)
                  {
                    // Assign a low precedence to extensions not in the user's list.
                    precedence = Integer.MAX_VALUE - 1;
                  }

                if (precedence < bestPrecedence)
                  {
                    bestPrecedence = precedence;
                    newLeader = imageId;
                  }
              }
          }
        return newLeader;
      }

    /**
     * Helper method to extract the file extension from a file name.
     *
     * @param fileName The name of the file.
     * @return The file extension, including the dot.
     */
    private String getFileExtension(String fileName)
      {
        int lastIndexOf = fileName.lastIndexOf(".");
        if (lastIndexOf == -1)
          {
            return ""; // No extension
          }
        return fileName.substring(lastIndexOf);
      }

    /**
     * Determines the new group leader by rotating the current leader.
     * Corresponds to specification criterion 'd'.
     *
     * @param oldLeader The ID of the current leader.
     * @param group     A sorted list of image IDs in the group.
     * @return The ID of the new leader.
     */
    @SuppressWarnings ("unused")
    public int getNewLeaderByRotation(int oldLeader, List<Integer> group)
      {
        if (group.size() <= 1)
          {
            return oldLeader;
          }
        Collections.sort(group);
        int leaderIndex    = group.indexOf(oldLeader);
        int newLeaderIndex = (leaderIndex + 1) % group.size();
        return group.get(newLeaderIndex);
      }

    /**
     * Updates the database to set a new leader for a group.
     * This is done by deleting all existing relations for the old group leader
     * and creating new relations pointing to the new leader.
     * The operation is performed in a transaction to ensure atomicity.
     *
     * @param oldLeader    The ID of the current leader.
     * @param newLeader    The ID of the new leader.
     * @param groupMembers A list of all member IDs in the group.
     */
    @SuppressWarnings ("unused")
    public void updateGroupLeader(int oldLeader, int newLeader, List<Integer> groupMembers) throws SQLException
      {
        String deleteQuery = "DELETE FROM ImageRelations WHERE object = ? AND type = 2";
        String insertQuery = "INSERT INTO ImageRelations (subject, object, type) VALUES (?, ?, 2)";

        try
          {
            // -- BEGIN TRANSACTION --
            connection.setAutoCommit(false);

            // Delete old group entries
            try (PreparedStatement pstmt = connection.prepareStatement(deleteQuery))
              {
                pstmt.setInt(1, oldLeader);
                pstmt.executeUpdate();
              }

            // Create new group entries with the new leader
            try (PreparedStatement pstmt = connection.prepareStatement(insertQuery))
              {
                for (int memberId : groupMembers)
                  {
                    if (memberId != newLeader)
                      {
                        pstmt.setInt(1, memberId);
                        pstmt.setInt(2, newLeader);
                        pstmt.addBatch();
                      }
                  }
                pstmt.executeBatch();
              }

            // -- COMMIT TRANSACTION --
            connection.commit();
          } catch (SQLException e)
          {
            // -- ROLLBACK TRANSACTION --
            connection.rollback();
            throw e;
          } finally
          {
            connection.setAutoCommit(true);
          }
      }

    /**
     * Filters a map of groups to include only those where all members are in a specific album or
     * its descendants.
     *
     * @param allGroups     A map of all groups found in the database.
     * @param rootAlbumPath The relative path of the album to use as the root for filtering.
     * @return A new map containing only the groups that are within the specified album scope.
     */
    @SuppressWarnings ("unused")
    public Map<Integer, List<Integer>> filterGroupsByAlbum(Map<Integer, List<Integer>> allGroups,
                                                           String rootAlbumPath) throws SQLException
      {
        // 1. Get the IDs of all albums within the specified scope (the root album and its 
        // descendants).
        CONSOLE.println("Filtering groups to album '" + rootAlbumPath + "' and its descendants" +
                           ".");
        Set<Integer> allowedAlbumIds = getScopedAlbumIds(rootAlbumPath);
        if (allowedAlbumIds.isEmpty())
          {
            CONSOLE.println("Warning: Could not find album or descendants for path '" + rootAlbumPath + "'. No groups will be processed.");
            return new HashMap<>();
          }

        // 2. Filter the groups.
        Map<Integer, List<Integer>> filteredGroups = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> entry : allGroups.entrySet())
          {
            int           leader  = entry.getKey();
            List<Integer> members = entry.getValue();
            if (isGroupInAlbumScope(members, allowedAlbumIds))
              {
                filteredGroups.put(leader, members);
              }
          }
        return filteredGroups;
      }

    /**
     * Finds the specified album and all its descendants by path, returning their collective IDs.
     * As per the specification, the album hierarchy is determined by the relativePath string.
     * An album is considered a descendant if its path starts with the root album's path.
     *
     * @param rootAlbumPath The relative path of the starting album (e.g., "/2024").
     * @return A set of all album IDs for the given album and its descendants.
     */
    private Set<Integer> getScopedAlbumIds(String rootAlbumPath) throws SQLException
      {
        Set<Integer> albumIds = new HashSet<>();
        // Use a LIKE query to find all albums whose path starts with the root path.
        // This is more efficient than fetching all albums and checking them in Java.
        String query = "SELECT id, relativePath FROM Albums WHERE relativePath LIKE ?";

        // The pattern rootAlbumPath + '%' will match the root album and all its children.
        try (PreparedStatement pstmt = connection.prepareStatement(query))
          {
            pstmt.setString(1, rootAlbumPath + "%");
            CONSOLE.println("Query: " + pstmt);
            try (ResultSet rs = pstmt.executeQuery())
              {
                while (rs.next())
                  {
                    albumIds.add(rs.getInt("id"));
                    CONSOLE.println("Found album " + rs.getInt("id") + " with path " + rs.getString(
                    "relativePath"));
                  }

              }
            CONSOLE.println("Found " + albumIds.size() + " albums under " + rootAlbumPath);
          }
        return albumIds;
      }

    /**
     * Checks if all images in a group belong to a set of allowed album IDs.
     *
     * @param groupMembers    A list of image IDs in the group.
     * @param allowedAlbumIds A set of album IDs that are in scope.
     * @return true if all images are in scope, false otherwise.
     */
    private boolean isGroupInAlbumScope(List<Integer> groupMembers,
                                        Set<Integer> allowedAlbumIds) throws SQLException
      {
        if (groupMembers.isEmpty())
          {
            return true;
          }

        // Prepare a query to get the album for all images in the group at once.
        String placeholders = String.join(",", Collections.nCopies(groupMembers.size(), "?"));
        String query        = "SELECT id, album FROM Images WHERE id IN (" + placeholders + ")";

        int foundImagesCount = 0;
        try (PreparedStatement pstmt = connection.prepareStatement(query))
          {
            for (int i = 0; i < groupMembers.size(); i++)
              {
                pstmt.setInt(i + 1, groupMembers.get(i));
              }

            try (ResultSet rs = pstmt.executeQuery())
              {
                while (rs.next())
                  {
                    foundImagesCount++;
                    int albumId = rs.getInt("album");
                    if (!allowedAlbumIds.contains(albumId))
                      {
                        // This group contains an image outside the scope, so the group is excluded.
                        return false;
                      }
                  }
              }
          }

        // The group is valid only if all its members were found and were in scope.
        return foundImagesCount == groupMembers.size();
      }



    /**
     * Main entry point for the command-line application.
     * Parses command-line arguments to determine the database path and normalization criteria.
     */
    public static void main(String[] args)
      {
        if (args.length < 2)
          {
            output("Usage: GroupNormalizer <db_path> <action> [qualifiers...]");
            return;
          }

        try
          {
            ArgumentParser parsedArgs = new ArgumentParser(args);
            CONSOLE.println("\nStarting GroupNormalizer "+Arrays.toString(args));
            // This block will only execute during a JUnit test run.

            if (runningJunit)
              {
                output("command line: " + Arrays.toString(args));
                if (parsedArgs.getGroupSelector() != null)
                  {    CONSOLE.println("Group Selector: " + parsedArgs.getGroupSelector());
                    output("Group Selector: " + parsedArgs.getGroupSelector());
                  }
                if (parsedArgs.getGroupLeaderSelector() != null)
                  { CONSOLE.println("Group Leader Selector: " + parsedArgs.getGroupLeaderSelector());
                    output("Group Leader Selector: " + parsedArgs.getGroupLeaderSelector());
                  }
                if (parsedArgs.getTagSelector() != null)
                  { CONSOLE.println("Tag Selector: " + parsedArgs.getTagSelector());
                    output("Tag Selector: " + parsedArgs.getTagSelector());
                  }
                if (parsedArgs.getLabelSelector() != null)
                  { CONSOLE.println("Label Selector: " + parsedArgs.getLabelSelector());
                    output("Label Selector: " + parsedArgs.getLabelSelector());
                  }
              }

            // This block will be skipped during a JUnit test run.
 //           if (!runningJunit)
              { String dbPath = parsedArgs.getDbPath();
                GroupNormalizer normalizer = new GroupNormalizer(dbPath);
                output("Successfully connected to the database.");

                // todo: Logic to use parsed arguments would go here

                normalizer.disconnect();
              }

          } catch (IllegalArgumentException e)
          {
            System.err.println("Argument parsing error: " + e.getMessage());
          } catch (SQLException e)
          {
            // This block is now safe to include, as it will only be reached in a non-test run.
           //fixme: if (!runningJunit)
              {
                System.err.println("Database connection failed: " + e.getMessage());
                e.printStackTrace();
              }
          }
      }
  }

