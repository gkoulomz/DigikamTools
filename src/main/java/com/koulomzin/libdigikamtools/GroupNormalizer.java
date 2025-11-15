package com.koulomzin.libdigikamtools;

import java.io.PrintStream;
import java.nio.channels.IllegalSelectorException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * This class provides methods to normalize groups of images in a Digikam database.
 * It can be used as a library or as a command-line tool.
 */
public class GroupNormalizer
  {
    private static final PrintStream CONSOLE = System.out;
    private static final boolean runningJunit = isJUnitTest();

    private Map<Integer, List<Integer>> groups = null;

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

    private String groupToString(Map.Entry<Integer, List<Integer>> group)
      {
        return group.getKey() + ": ("
               + group.getValue().stream()
                .map(String::valueOf)
                 .collect(Collectors.joining(", "))
               + ")";
      }
    /**
     * when in Junit, will print into both the captured Junit stream, as well as to the console
     * When not in Junit, will only print to the console.
     *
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
    private void disconnect()
      {
        try
          {
            if (connection != null && !connection.isClosed())
              {
                connection.close();
            }
          } catch (SQLException e)
          {
            output("Exception while closing DB: " + e.getMessage());
            }
      }

    /**
     * Fetches all image groups from the database, organizing them by their group leader.
     *
     * @return A map where the key is the group leader's ID and the value is a list of all member
     * IDs (including the leader).
     */
    @SuppressWarnings ("unused")
    public Map<Integer, List<Integer>> getAllGroups() throws SQLException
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
     * Scans the all groups in db and selects those which match the selection criteria.
     *
     * @param parsedArgs Contains selection criteria
     * @return Only those groups which match the selection criteria.
     * @throws SQLException
     */
    @SuppressWarnings ("unused")
    public Map<Integer, List<Integer>> getSelectGroups(ArgumentParser parsedArgs) throws SQLException

      { //Note: the approach here is a  bit brute force, getting all the groups, then winnowing them down.
        //It is probably possible to do at least some of this in the query.
        Map<Integer, List<Integer>> groups = getAllGroups();
        GroupSelector groupSelector = parsedArgs.getGroupSelector();
        if (groupSelector != null)
          { String album = groupSelector.getSubAlbum();
            if (album != null && album != "")
              {
                groups = filterGroupsByAlbum(groups, album);
              }
            if (0 < groupSelector.getMinGroupSize() || groupSelector.getMaxGroupSize() < Integer.MAX_VALUE)
              { groups = filterGroupsBySize(groups,
                                            groupSelector.getMinGroupSize(),
                                            groupSelector.getMaxGroupSize());
              }
            if (groups.size() <= 0)
              { output("WARNING: No groups were found that match the selection criteria");
              }
         }
        else output("Note: No selector was specified");
        return groups;
      }

    /**
     * Retrieves the creation date for a specific image.
     *
     * @param imageId The ID of the image.
     * @return The creation date as a Unix timestamp, or -1 if not found.
     */
    private long getImageCreationDate(int imageId) throws SQLException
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
    private ImageInfo getImageInfo(int imageId) throws SQLException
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
     * Gets a new leader for the group, based on the parsed arguments.
     * For now, byDate, bySize, byExtension are considered to be mutually exclusive.
     *
     * @param group
     * @param parsedArguments
     * @return
     * @throws SQLException
     */
    private int getNewLeader(List<Integer> group,
                             ArgumentParser parsedArguments)
    throws SQLException, IllegalStateException
      { GroupLeaderSelector selector = parsedArguments.getGroupLeaderSelector();
        List<String> extensions = selector.getExtensionPrecedence();
        GroupLeaderSelector.MIN_MAX ageParam = selector.getByAge();
        GroupLeaderSelector.MIN_MAX sizeParam = selector.getBySize();
        int newLeader = -1;
        if (extensions != null)
          { newLeader = getNewLeaderByExtension(group,extensions);
          }
        else if (ageParam != null)
          {
            newLeader = getNewLeaderByDate(group, ageParam);
          }
        else if (sizeParam != null)
          {
            newLeader = getNewLeaderByFileSize(group, sizeParam);
          }
        if (newLeader == -1)
          { throw (new IllegalStateException("was not able to find a new leader"));
          }
        return newLeader;
      }
    /**
     * Determines the new group leader based on the image creation date.
     * Corresponds to specification criterion 'a'.
     *
     * @param group  A list of image IDs in the group.
     * @param newest_oldest GroupLeaderSelector.MIN_MAX.MIN means newest (minimum age).
     *                      while MAX means oldest (maxiumum age).
     * @return The ID of the new leader; -1 if unable to find one.
     */
    @SuppressWarnings ("unused")
    private int getNewLeaderByDate(List<Integer> group,
                                   GroupLeaderSelector.MIN_MAX newest_oldest)
                            throws SQLException
      { int  newLeader  = -1;
        long latestDate = Long.MIN_VALUE;
        long earliestDate = Long.MAX_VALUE;
        if (newest_oldest == GroupLeaderSelector.MIN_MAX.MIN)
          {
            for (int imageId : group)
              {
                long creationDate = getImageCreationDate(imageId);
                  if (creationDate != -1 //only consider valid dates
                      &&
                      creationDate > latestDate) // new latest date
                    { latestDate = creationDate;
                      newLeader = imageId;
                    }
                }
              return newLeader;
            }
        else if (newest_oldest == GroupLeaderSelector.MIN_MAX.MAX)
          {
            for (int imageId : group)
              {
                long creationDate = getImageCreationDate(imageId);
                if (creationDate != -1 //only consider valid dates
                    &&
                    creationDate < earliestDate) // new latest date
                  { earliestDate = creationDate;
                    newLeader = imageId;
                  }
              }
              return newLeader;
            }
        throw new IllegalArgumentException("should never get here - enum only has MIN and MAX values");
        //return -1;
      }

    /**
     * Determines the new group leader based on the image file size.
     * Corresponds to specification criterion 'b'.
     *
     * @param group   A list of image IDs in the group.
     * @param smallest_largest
     * @return The ID of the new leader; -1 if could not find one.
     */
    @SuppressWarnings ("unused")
    private int getNewLeaderByFileSize(List<Integer> group,
                                       GroupLeaderSelector.MIN_MAX smallest_largest)
                                    throws SQLException
      { int  newLeader    = -1;
        long extremeSize;

        if (smallest_largest == GroupLeaderSelector.MIN_MAX.MIN)
          { //looking for smallest
            extremeSize = Integer.MAX_VALUE;
            for (int imageId : group)
              {
                ImageInfo info = getImageInfo(imageId);
                if (info != null)
                  {
                    if (info.size < extremeSize)
                      {
                        extremeSize = info.size;
                        newLeader = imageId;
                      }
                  }
                return newLeader;
              }
          }
        else
        if (smallest_largest == GroupLeaderSelector.MIN_MAX.MAX)
          {//looking for smallest
            extremeSize = Integer.MIN_VALUE;
            for (int imageId : group)
              { ImageInfo info = getImageInfo(imageId);
                if (info != null)
                  {
                    if (info.size < extremeSize)
                      {
                        extremeSize = info.size;
                      newLeader = imageId;
                    }
                  }
              }
              return newLeader;
          }
          throw new IllegalArgumentException("should never get here, both values of MIN_MAX tested," );
          //return -1;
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
    private int getNewLeaderByExtension(List<Integer> group,
                                        List<String> extensionPrecedence)
                                throws SQLException
      { int newLeader      = -1;
        int bestPrecedence = Integer.MAX_VALUE;

        for (int imageId : group)
          { ImageInfo info = getImageInfo(imageId);
            if (info != null)
              { String extension  = getFileExtension(info.name);
                int    precedence = extensionPrecedence.indexOf(extension.toLowerCase());
                if (precedence == -1)
                  {
                    // Assign a low precedence to extensions not in the user's list.
                    precedence = Integer.MAX_VALUE - 1;
                  }

                if (precedence < bestPrecedence)
                  { bestPrecedence = precedence;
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
      { int lastIndexOf = fileName.lastIndexOf(".");
        if (lastIndexOf == -1)
          { return ""; // No extension
          }
        return fileName.substring(lastIndexOf);
      }

      //todo: abandon idea of rotation, since db will not honor any
      // order I try to impose.  However, a SWAP for groups fo 2 would be well
      // defined.
    /**
     * Determines the new group leader by rotating the current leader.
     * Corresponds to specification criterion 'd'.
     *
     * @param oldLeader The ID of the current leader.
     * @param group     A sorted list of image IDs in the group.
     * @return The ID of the new leader.
     */
    @SuppressWarnings ("unused")
    private int getNewLeaderByRotation(int oldLeader, List<Integer> group)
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
     * @param group    The map entry representing the group.
     * @param newLeader    The ID of the new leader.
     * @return A new Map.Entry representing the updated group.
     */
    @SuppressWarnings ("unused")
    private Map.Entry<Integer,List<Integer>> updateGroupLeader(Map.Entry<Integer,List<Integer>> group,
                                                               int newLeader)
                                                               throws SQLException
      {
        String deleteQuery          = "DELETE FROM ImageRelations WHERE object = ? AND type = 2";
        String insertQuery          = "INSERT INTO ImageRelations (subject, object, type) VALUES (?, ?, 2)";
        int           oldLeader     = group.getKey();
        List<Integer> groupMembers  = group.getValue();
        Map.Entry<Integer,List<Integer>> newGroup = null;

        try
          { // -- BEGIN TRANSACTION --
            connection.setAutoCommit(false);

            // Delete old group entries
            try (PreparedStatement pstmt = connection.prepareStatement(deleteQuery))
              {
                pstmt.setInt(1, oldLeader);
                pstmt.executeUpdate();
              }

            // Create new group entries with the new leader
            try (PreparedStatement pstmt = connection.prepareStatement(insertQuery))
              { for (int memberId : groupMembers)
                  { if (memberId != newLeader)
                      { pstmt.setInt(1, memberId);
                        pstmt.setInt(2, newLeader);
                        pstmt.addBatch();
                      }
                  }
                pstmt.executeBatch();
              }

            // -- COMMIT TRANSACTION --
            connection.commit();
            newGroup = new AbstractMap.SimpleEntry<>(newLeader, groupMembers);
          } catch (SQLException e)
          { // -- ROLLBACK TRANSACTION --
            connection.rollback();
            throw e;
          } finally
          {
            connection.setAutoCommit(true);
          }
        return newGroup;
      }

    /**
     * Filters a map of groups to include only those where the size of the group falls withing
     * the specified range, inclusive.
     *
     * @param groups  HashMap containing the groups to filter
     * @param minSize smallest permitted group size (including leader)
     * @param maxSize largest permiotted group size (including leader)
     * @return hash containing groups whose size is within the specified range, inclusive.
     * @throws SQLException
     */
    @SuppressWarnings ("unused")
    private Map<Integer, List<Integer>> filterGroupsBySize(Map<Integer, List<Integer>> groups,
                                                           int minSize,
                                                           int maxSize) throws SQLException
      {
        Map<Integer, List<Integer>> filteredGroups = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> entry : groups.entrySet())
          {
            int           leader    = entry.getKey();
            List<Integer> members   = entry.getValue();
            int           groupSize = members.size();
            if (minSize <= groupSize && groupSize <= maxSize)
              {
                filteredGroups.put(leader, members);
              }
          }
        return filteredGroups;
      }
    /**
     * Filters a map of groups to include only those where all members are in a specific album or
     * its descendants.
     *
     * @param groups        A map of all groups to be filtered.
     * @param rootAlbumPath The relative path of the album to use as the root for filtering.
     * @return A new map containing only the groups that are within the specified album scope.
     */
    @SuppressWarnings ("unused")
    private Map<Integer, List<Integer>> filterGroupsByAlbum(Map<Integer, List<Integer>> groups,
                                                            String rootAlbumPath) throws SQLException
      { // 1. Get the IDs of all albums within the specified scope (the root album and its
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
        for (Map.Entry<Integer, List<Integer>> entry : groups.entrySet())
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
     * @param groupMembers    A list of image IDs in the g
     * @param allowedAlbumIds A set of album IDs that are in scope.
     * @return true if all images are in scope, false otherwise.
     */
    private boolean isGroupInAlbumScope(List<Integer> groupMembers,
                                        Set<Integer> allowedAlbumIds) throws SQLException
      {
        if (groupMembers.isEmpty())
          {
            return true; //??I will consider the empty list of image ids to always be in scope??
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
     * Replaces all group leaders according to the qualifiers specified in parsedArgs.
     *
     * @param groups     the selected groups, passed as a map of group leaders to members.
     * @param parsedArgs The parsed command-line arguments.
     */
    void replaceLeaderOfAllGroups(Map<Integer, List<Integer>> groups,
                                  ArgumentParser parsedArgs)
      {
        for (Map.Entry<Integer, List<Integer>> group : groups.entrySet())
          { int oldLeader = group.getKey();
            GroupLeaderSelector selector = parsedArgs.getGroupLeaderSelector();
            output("Processing group " + groupToString(group));
            try
              { int newLeader = getNewLeader(group.getValue(), parsedArgs);
                if (newLeader != oldLeader)
                  { group = updateGroupLeader(group, newLeader);
                    output("resulting group " + groupToString(group) + " with new leader");
                  }
                else
                  { output("new leader would be same as old; do nothing.");
                  }
              } catch (SQLException e)
              {
                System.err.println("Database group update failure: " + e.getMessage());
                System.exit(-1);
              }
          }//end of groups loop
      }

    /**
     * Main entry point for the command-line application.
     * Parses command-line arguments to determine the database path and normalization criteria.
     */
    public static void main(String[] args)
      { if (isJUnitTest())
          output("Running in JUnit test mode");

        if (args.length < 2)
          { output("Usage: GroupNormalizer <db_path> <action> [qualifiers...]");
            return;
          }
        GroupNormalizer normalizer = null;
        try
          { ArgumentParser parsedArgs = new ArgumentParser(args);
            CONSOLE.println("\nStarting GroupNormalizer " + Arrays.toString(args));

//             This block will only execute during a JUnit test run.
//            if (runningJunit)
//              { output("command line: " + Arrays.toString(args));
//                if (parsedArgs.getGroupSelector() != null)
//                  { output("Group Selector: " + parsedArgs.getGroupSelector());
//                  }
//                if (parsedArgs.getGroupLeaderSelector() != null)
//                  { output("Group Leader Selector: " + parsedArgs.getGroupLeaderSelector());
//                  }
//                if (parsedArgs.getTagSelector() != null)
//                  { output("Tag Selector: " + parsedArgs.getTagSelector());
//                  }
//                if (parsedArgs.getLabelSelector() != null)
//                  { output("Label Selector: " + parsedArgs.getLabelSelector());
//                  }
//              }

            String dbPath = parsedArgs.getDbPath();
            normalizer = new GroupNormalizer(dbPath);
                output("Successfully connected to the database.");

            Map<Integer, List<Integer>> groups = normalizer.getSelectGroups(parsedArgs);
            output("Found " + groups.size() + " groups");
            if (groups.size() > 0)
              {
                normalizer.replaceLeaderOfAllGroups(groups, parsedArgs);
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
