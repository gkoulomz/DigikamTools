/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import java.io.PrintStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.stream.Collectors;

import static com.koulomzin.libdigikamtools.RangeInt.DEFAULT_SIZE_RANGE;

/**
 * {@link GroupNormalizer} is a tool for normalizing digikam image groups.  <p>Digkam <em>groups</em> are sets of
 *  closely related images (e.g. raw, tiff, jpg) grouped together as a single item for the
 * purpose of tagging, rating, etc. The <em>leader</em> of a group is the representative image which is shown by Kigikam
 * when the rest of the group's members are "hidden". Usually, these appear with "window dressing" around the thumbnail. While the group is hidden in this manner, any ratings or tags applied
 * to the leader are propagated to all the members.  However, it is possible to change the ratings or tags individually,
 * leading to inconsistencies within the group.  This leads to confusion and unexpected behaviors in filtering and searches.
 * Additionally, Digikam does not always allow the user to determine which image (e.g. jpg vs tiff vs. raw) is to be
 * the leader when a group is formed.  Depending on use cases, this can be an inconvenience.
 *<p>
 *   {@link GroupNormalizer} can change the leadership of groups and/or make the ratings and tags of all group members be the same.  It can:
 *</p>
 *
 * <ul>
 * <li>modify which member of an image group is the group leader </li>
 * <ul><li>The new leader can be choses by its extension.  A precedence is defined by a list of extensions
 * provided on the command line, and the member with the highest precedence extension is made leader. </li>
 * <li>The new leader can be chosen by its size relative to other members of the group, i.e. if it
 * is the smallest or the largest member of the group.</li>
 * <li>The new leader can be chosen by its age relative to other members of the group, i.e. if it
 * is the oldest or newest member of the group.</li>
 * </ul>
 * <li>Make tags of all image within the group be the same</li>
 * <ul>
 *   <li>The tags of all members can be made to be the same as the leader's tags.</li>
 *   <li>The tags of all members can be made to be the union of all the group's tags.</li>
 *   <li>The tags of all members can be made to be the intersection of all the group's tags</li>
 * </ul>
 * <li>Made ratings of all images within the group be the same:</li>
 * <ul>
 *   <li>The ratings of all members can be set to be the same as the leader's rating</li>
 *   <li>The ratings of all members can be set to the lowest rating found in the group.</li>
 *   <li>The ratings of all members can be set to the highest rating found in the group</li>
 * </ul>
 * <li>The scope of these actions can be limited in several ways:</li>
 * <ul>
 *   <li>Processed groups can be limited to those falling within a range of group sizes.</li>
 *   <li>Processing can be limited to only those groups which fall within a specified
 *   album or its subalbums.</li>
 * </ul>
 * </ul>
 * <p>
 * The parameters which control GroupNormalizer's behavior are passed in by an instance of {@link ParsedArguments}.
 * This instance can be created by a command line parser like {@link RecursiveParser}, or by
 * any other means.
 *<p>
 * <b><em>IMPORTANT NOTE:</em></b> GroupNormalizer changes ONLY database entries.  It DOES NOT change anything
 * in the file system.  It is your responsibility to make Digikam write the changed attributes
 * out to the image sidecars (or the image files).  There are a couple of ways to do this:
 * <ul>
 *   <li>Select all the modified images.  Then, in the main menu, select
 * <code>Items</code> >  <code>write metadata to file</code>.  This can also be done under <code>album</code> .</li>
 * <li>As a convenience, GroupNormalizer assigns a top level tag called <code>SyncRequired</code> to each image whose
 * tags or ratings have been modified.   You can use this tag to select the images whose metadata must be
 * synchronized, and proceed as above.  A slightly quicker approach is to simply delete this tag
 * with the tags manager.  That will trigger the removal of the tag from all affected images, which
 * will in turn trigger a synchronization.</li>
 *</ul>
 *
 */
public class GroupNormalizer
  {
    private static final PrintStream CONSOLE = System.out;
    private static final boolean runningJunit = isJUnitTest();

    private  int tagsAddedCount   = 0;
    private  int tagsDeletedCount    = 0;
    private  int imagesReTaggedCount = 0;
    private  int groupsModifiedCount = 0;

    /**
     * A simple data class to hold essential image information.
     */
    protected record ImageInfo(int id, String name, long size)
      {
      }


    private static void normalize(ParsedArguments parsedArgs)
      { GroupNormalizer normalizer = null;
        int modifiedCount = 0;
        try
          { String dbPath = parsedArgs.getDbPath();
            normalizer = new GroupNormalizer(dbPath);

            Map<Integer, List<Integer>> selectedGroups = normalizer.getSelectGroups(parsedArgs);
            // map: leader -> list of groupMembers; were member and leader are imageId's
            output("Selected " + selectedGroups.size() + " groups");
            if (selectedGroups.isEmpty())
              { return;
              }

            RecursiveParser.ActionClause actionClause = parsedArgs.getActionClause();
            if (actionClause == null  || actionClause.noActionIsDefined())
              { output("Warning: no actions specified.");
                return;
              }
//            if (actionClause.getListClause() != null)
//              { normalizer.listGroups(selectedGroups);
//              }

            if( actionClause.getLeaderSelectedClause()!=null)
              { modifiedCount += normalizer.replaceLeaderOfAllGroups(selectedGroups, parsedArgs);
              }

            modifiedCount += normalizer.unifyAllGroupTags(selectedGroups, parsedArgs);

            modifiedCount += normalizer.unifyAllGroupRatings(selectedGroups, parsedArgs);

            if (actionClause.getListClause() != null)
              { if (modifiedCount > 0)
                { testOutput("reload groups");
                  selectedGroups = normalizer.getSelectGroups(parsedArgs);
                }
                normalizer.listGroups(selectedGroups);
              }
            if (modifiedCount > 0)
              output("\n IMPORTANT:  Don't forget to synchronize your changes in Digikam!!\n");
          }

        catch (SQLException e)
          { System.err.println("Database connection failed: " + e.getMessage());
            e.printStackTrace();
          }
        finally
          { if (normalizer != null)
            { normalizer.disconnect();
            }
          }
      }


    /**
     * Helper method to check if the code is being run by a JUnit test.
     *
     * @return true if running under JUnit, false otherwise.
     */
    protected  static boolean isJUnitTest()
      {
        try
          {
            Class.forName("org.junit.jupiter.api.Test");
            return true;
          } catch (ClassNotFoundException e)
          {
            return false;
          }
      }

    protected  String groupToString(Map.Entry<Integer, List<Integer>> group)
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
     * @param text The text to be printed.
     */
    protected static void output(String text)
      { System.out.println(text);  //goes to Junit when under Junit, stdout otherwise.
        if (runningJunit)
          { CONSOLE.println(text); //Always goes to stdout
          }
      }

    protected static void testOutput(String text)
      { if (runningJunit)
        System.out.println("JU::"+text);  //only emitted if under test.  Junit tests will inspect this output.
      }
    private final Connection connection;

    /**
     * Establishes a connection to the Digikam database.
     *
     * @param dbPath The path to the digikam database file e.g. digikam4.db.
     *
     * <p>The standard JDBC URL syntax for connecting to a local file with SQLite is just
     * jdbc:sqlite:path/to/your/database.db.
     * <p>The // syntax is typically used for server-based databases to specify a
     * hostname (e.g., jdbc:mysql://hostname/db).
     * <p>When the SQLite JDBC driver sees the non-standard URL
     * jdbc:sqlite://C:/..., it doesn't know how to interpret it as a file path. Instead of throwing an error, it falls
     * back to a default behavior: <em>it creates a new, temporary, anonymous database in memory</em>.This means that every
     * single time you run a test:1.GroupNormalizer.main() is called.2.A new GroupNormalizer() is created.3.The
     * constructor creates a brand new, empty, in-memory database that exists only for that single test run.4.Your test
     * passes because it successfully modifies this temporary database.5.When the test finishes, the in-memory database
     * is instantly discarded.The next time you run the test, the whole process repeats with another new, empty
     * database. This is why the state is always reset.
     *
     * */
    public GroupNormalizer(String dbPath) throws SQLException
      {
        String dbUrl = "jdbc:sqlite:" + dbPath;
        output("Connecting to database: " + dbUrl);
        connection = DriverManager.getConnection(dbUrl);
      }

    /**
     * Disconnects from the database.
     */
    protected void disconnect()
      {
        try
          {
            if (connection != null && !connection.isClosed())
              { //output("Closing DB connection");
                connection.close();
            }
          } catch (SQLException e)
          {
            output("Exception while closing DB: " + e.getMessage());
            }
      }

    /**
     * Fetches all image groups from the database, organizing them by their group leader.
     * Read-only w.r.t DB, does not wrap work in txn.
     *
     * @return A map where the key is the group leader's ID and the value is a list of all member
     * IDs (including the leader).
     */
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
          { entry.getValue().add(entry.getKey());
          }

        return groups;
      }

    /**
     * Scans the all groups in db and selects those which match the selection criteria.
     *
     * @param parsedArgs Contains selection criteria.  Currently selection criteria can include
     *                   group size and/or album sub tree.
     * @return Only those groups which match all selection criteria.
     * @throws SQLException If there is a database error.
     */
       Map<Integer, List<Integer>> getSelectGroups(ParsedArguments parsedArgs) throws SQLException
      { //Note: the approach here is a  bit brute force, getting all the groups, then winnowing them down.
        //It is probably possible to do at least some of this in the query.
        //RecursiveParser.SelectClause selectClause = parsedArgs.parsedArgs.getSelectClause();
        //RecursiveParser.SizeClause   sizeClause   = selectClause.getSizeClause();

        //RangeInt sizeRange = new RangeInt(sizeClause.min,sizeClause.max);
        //GroupSelector groupSelector = new GroupSelector(sizeRange,subAlbum);

        Map<Integer, List<Integer>> groups    = getAllGroups();
        String                      album     = parsedArgs.getAlbum();
        RangeInt                    sizeRange = parsedArgs.getSizeRange();
        output("Album path = "+album);
        if (album != null && !album.isEmpty())
          { groups = filterGroupsByAlbum(groups, album);
          }
        if (sizeRange != null)
          { groups = filterGroupsBySize(groups, sizeRange);
          }
        if (groups.isEmpty())
              { output("WARNING: No groups were found that match the selection criteria");
              }

        return groups;
      }

    /**
     * Retrieves the creation date for a specific image.
     * Read-only w.r.t DB, does not wrap work in txn.
     * @param imageId The ID of the image.
     * @return The creation date as a milliseconds of epoch, or -1 if not found. Assumes Zulu.
     */
    protected long getImageCreationDate(int imageId) throws SQLException
      {
        String query = "SELECT creationDate FROM ImageInformation WHERE imageId = ?";
        String date = null;
        try (PreparedStatement stmt = connection.prepareStatement(query))
          { stmt.setInt(1, imageId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next())
                { date        = rs.getString("creationDate");
                  Instant instant     = Instant.parse(date + "Z"); // Append 'Z' to indicate UTC
                  return instant.toEpochMilli();
                }
          }
        catch (DateTimeParseException e)
          { output("Error parsing creation date "+date+" for image " + imageId + ": " + e.getMessage());
            throw new SQLException("Error parsing creation date: " + e.getMessage());
          }
        catch (SQLException e)
          { output("Error retrieving creation date for image " + imageId + ": " + e.getMessage());
            throw new SQLException("Error retrieving creation date: " + e.getMessage());
          }
        return -1;
      }

    /**
     * Retrieves the name and file size for a specific image.
     * Read-only w.r.t DB, does not wrap work in txn.
     * @param imageId The ID of the image.
     * @return An ImageInfo object, or null if not found.
     */
    protected ImageInfo getImageInfo(int imageId) throws SQLException
      {
        String query = "SELECT name, fileSize FROM Images WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query))
          {  pstmt.setInt(1, imageId);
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
     * Given an imageId, retieves the path to the album containing the image and returns this path postfixed
     * with the imageFile name.
     *  Read-only w.r.t DB, does not wrap work in txn.
     * @param imageId The id of the image whose path we want
     * @return The path to this image (in Digikam's album hierarchy), from the collection root.
     * @throws SQLException If DB complains
     */
      protected String getImagePath(int imageId) throws SQLException
        { String query = "SELECT Albums.relativePath, Images.name FROM Images INNER JOIN Albums ON Images.album = Albums.id WHERE Images.id = ?";
          try (PreparedStatement pstmt = connection.prepareStatement(query))
            {  pstmt.setInt(1, imageId);
              try (ResultSet rs = pstmt.executeQuery())
                { if (rs.next())
                    { String name = rs.getString("name");
                      String relPath = rs.getString("relativePath");
                      //long   size = rs.getLong("fileSize");
                      return relPath +"/"+ name;
                    }
                }
            }
          return null;

        }
    /**
     * Retrieves the tags paths associated with a specified image.
     *  Read-only w.r.t DB, does not wrap work in txn.
     * @param imageId Image whose tag paths we want. Note that the image only hold the
     *                "leaf" node of a tag path.  To get the whole path (which, logically
     *                speaking is the actual real "tag"), one has to navigate up the tree
     *                from the leaf.  This is done by SQL (generated by Gemni after a number
     *                of clarifying prompts).
     * @return  A HashSet of tag paths (as an LinkedList ) associated with the image.
     * The LinkedList of contains the tags in descending order from root down to the leaf.
     * @throws SQLException If there is a database error.
     */
    protected  TagSet getImageTags(int imageId) throws SQLException
      { String imageTagsQuery =
            "SELECT T.id as TagId, T.name as TagName, T.pid as ParentId, IT.imageid as ImageId"+
            " FROM Tags T "+
            " JOIN ImageTags IT ON T.id = IT.tagid"+
            " WHERE IT.imageid = ?"+
                   " AND t.id NOT IN  ( SELECT tagid FROM TagProperties WHERE property = 'internalTag') "+
            " order by TagId";
          //      result looks like:
          //   tagId Name            ParentId ImageId
          //   10	  Color Label None	1	      620
          //   24	  Purpose	          0	      620
          //   24	  Purpose	          0	      621
          //   25	  info	            24	    620
          //   25	  info	            24	    621

        TagSet tagSet = new TagSet();
        int addCount = 0;
        try (PreparedStatement pstmt = connection.prepareStatement(imageTagsQuery))
          { pstmt.setInt(1, imageId);
            ResultSet rs = pstmt.executeQuery();
            while  (rs.next()) // consume all the tags in all the path segments
              { Tag t = new Tag(rs.getInt("TagId"),
                                rs.getInt("Parentid"),
                                rs.getString("TagName"));

                tagSet.union(t); //accumulate tags
                addCount++;
                //output(String.format("Added tag %s to imageId %d",t,imageId));
              }
          }
        //output(String.format("added total of %d tags to image %d",addCount,imageId));
        return tagSet;
      }


    /**
     * Gets a new leader for the group, based on the parsed arguments.
     * For now, byDate, bySize, byExtension are considered to be mutually exclusive.
     *
     * @param group A list of image IDs in the group from which a (new) leader is to be selected.
     * @param parsedArguments Criteria for selecting the new leader.
     * @return The ID of the new leader; -1 if unable to find one.
     * @throws SQLException If there is a database error.
     */
     int getNewLeader(List<Integer> group,
                              ParsedArguments parsedArguments)
    throws SQLException, IllegalStateException
      {
        Keyword leaderSelectKeyword = parsedArguments.getLeaderSelector();
        int     newLeader = -1;
        switch (leaderSelectKeyword)
          { case LEADER_SELECTOR_BY_AGE_OLDEST, LEADER_SELECTOR_BY_AGE_NEWEST:
              newLeader = getNewLeaderByDate(group, leaderSelectKeyword);
              break;
            case LEADER_SELECTOR_BY_SIZE_LARGEST, LEADER_SELECTOR_BY_SIZE_SMALLEST:
              newLeader = getNewLeaderByFileSize(group, leaderSelectKeyword);
              break;
            case LEADER_SELECTOR_BY_EXTENSION:
              String extensions = parsedArguments.getExtensions();
              List<String> extList = Arrays.asList(extensions.split(","));
              newLeader = getNewLeaderByExtension(group,extList);
        }
        return newLeader;
      }
    /**
     * Determines the new group leader based on the image creation date.
     * Corresponds to specification criterion 'a'.
     *
     * @param group  A list of image IDs in the group.
     * @param keyword Indicates whether to select NEWEST or OLDEST file as Leader.
     * @return The ID of the new leader; -1 if unable to find one.
     */
    @SuppressWarnings ("unused")
    protected int getNewLeaderByDate(List<Integer> group,
                                   Keyword keyword)
                            throws SQLException
      { int  newLeader    = -1;
        long latestDate   = Long.MIN_VALUE;
        long earliestDate = Long.MAX_VALUE;
        switch (keyword)
          { case LEADER_SELECTOR_BY_AGE_NEWEST:
              { for (int imageId : group)
                  { long creationDate = getImageCreationDate(imageId);
                    testOutput(String.format("[%d]:age=%d",imageId,creationDate));
                    if (creationDate != -1 //only consider valid dates
                        &&
                        creationDate > latestDate) // new latest date
                      { latestDate = creationDate;
                        newLeader = imageId;
                      }
                  }
                break;
              }
            case LEADER_SELECTOR_BY_AGE_OLDEST:
              { for (int imageId : group)
                  { long creationDate = getImageCreationDate(imageId);
                    testOutput(String.format("[%d]:age=%d",imageId,creationDate));
                    if (creationDate != -1 //only consider valid dates
                        &&
                        creationDate < earliestDate) // new latest date
                      { earliestDate = creationDate;
                        newLeader = imageId;
                      }
                  }
                break;
              }
            default:
            {throw new IllegalArgumentException("should never get here - enum only has MIN and MAX values");}
          }
        return newLeader;
      }

    /**
     * Determines the new group leader based on the image file size.
     * Corresponds to specification criterion 'b'.
     *
     * @param group   A list of image IDs in the group.
     * @param keyword Indicates whether to pick SMALLEST or LARGEST image as Leader.
     * @return The ID of the new leader; -1 if could not find one.
     */
    @SuppressWarnings ("unused")
    protected int getNewLeaderByFileSize(List<Integer> group,
                                       Keyword keyword)
                                    throws SQLException
      { int  newLeader    = -1;
        String newLeaderName = null;
        switch (keyword)
          { case LEADER_SELECTOR_BY_SIZE_SMALLEST:
              { //looking for smallest
                testOutput("Looking for smallest image in group:");
                long smallestSize = Long.MAX_VALUE;
                for (int imageId : group)
                  { ImageInfo info = getImageInfo(imageId);//from Images table
                    if (info != null)
                      { testOutput(String.format("[%d]%s.size = %d",imageId,info.name,info.size));
                        if (info.size < smallestSize)
                          { smallestSize = info.size;
                            newLeaderName = info.name;
                            newLeader = imageId;
                          }
                      }
                  }
                testOutput(String.format("selected: [%d]%s (%d)",newLeader,newLeaderName,smallestSize));
                break;
              }
            case LEADER_SELECTOR_BY_SIZE_LARGEST:
              {//looking for largest
                long largestSize  = Long.MIN_VALUE;
                testOutput("Looking for largest image in group:");
                for (int imageId : group)
                  { ImageInfo info = getImageInfo(imageId);
                    if (info != null)
                      { testOutput(String.format("  [%d]%s: %d",imageId,info.name,info.size));
                        if (info.size > largestSize)
                          { largestSize = info.size;
                            newLeader = imageId;
                          }
                      }
                  }
                testOutput(String.format("selected: %s (%d)",newLeaderName,largestSize));
                break;
              }
            default:
              { throw new IllegalArgumentException("should never get here, keyword is not LARGEST or SMALLEST");
              }
          }
        return newLeader;
      }

    /**
     * Determines the new group leader based on file extension precedence.
     * @param group               A list of image IDs in the group.
     * @param extensionPrecedence A list of extensions in order of precedence.
     * @return The ID of the new leader.  If no member's extension is superior to the others
     *         according to extension precedence, return -1
     */
    @SuppressWarnings ("unused")
    protected int getNewLeaderByExtension(List<Integer> group,
                                        List<String> extensionPrecedence)
                                throws SQLException
      { int newLeader      = -1;
        int bestPrecedence = Integer.MAX_VALUE;
        int precedence;
        ImageInfo info = null;
        int precedenceChange = 0;
         for (int imageId : group)
          { info = getImageInfo(imageId);
             if (info != null)
              { String extension  = getFileExtension(info.name).toLowerCase();
                precedence = extensionPrecedence.indexOf(extension.toLowerCase());
                if (precedence == -1)
                  {// Assign a low precedence to extensions not in the user's list.
                    precedence = Integer.MAX_VALUE;
                  }
                //precedence is defined as lower is better
                if (precedence < bestPrecedence)
                  { bestPrecedence = precedence;
                    newLeader = imageId;
                    precedenceChange++;
                  }
                testOutput(String.format("Precedence %d assigned to %d:%s",precedence,imageId,info.name));
              }
          }
        int returnLeader = (precedenceChange > 1 ? newLeader : -1);
        if (newLeader > -1)
          { if (info == null) throw new SQLException("image info is null");
            testOutput(String.format("New leader has precedence %d - %d:%s",
                                 bestPrecedence, newLeader, info.name));
          }
        return newLeader;
      }

    /**
     * Helper method to extract the file extension from a file name.
     *
     * @param fileName The name of the file.
     * @return The file extension, including the dot.
     */
    protected String getFileExtension(String fileName)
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
//    @SuppressWarnings ("unused")
//    protected int getNewLeaderByRotation(int oldLeader, List<Integer> group)
//      {
//        if (group.size() <= 1)
//          {
//            return oldLeader;
//          }
//        Collections.sort(group);
//        int leaderIndex    = group.indexOf(oldLeader);
//        int newLeaderIndex = (leaderIndex + 1) % group.size();
//        return group.get(newLeaderIndex);
//      }

    /**
     * Updates the database to set a new leader for a group.
     * This is done by deleting all existing relations for the old group leader
     * and creating new relations pointing to the new leader.
     * The operation wraps its work in a new transaction if a transaction is not already running.
     * Leadership changes do not affect either the image file or their related xmp files, so
     * synchronization with the file system is not necessary.
     * @param group    The map entry representing the group; contains a list of member imageId's.
     * @param newLeader    The imageId of the new leader.
     * @return A new Map.Entry representing the updated group.
     */
    @SuppressWarnings ("unused")
    protected Map.Entry<Integer,List<Integer>> replaceGroupLeader(Map.Entry<Integer,List<Integer>> group,
                                                                int newLeader)
                                                               throws SQLException
      {
        String deleteQuery          = "DELETE FROM ImageRelations WHERE object = ? AND type = 2";
        String insertQuery          = "INSERT INTO ImageRelations (subject, object, type) VALUES (?, ?, 2)";
        int           oldLeader     = group.getKey();
        List<Integer> groupMembers  = group.getValue();
        Map.Entry<Integer,List<Integer>> newGroup ;

        boolean previousAutoCommit = connection.getAutoCommit();
        boolean transactionWasAlreadyRunning = !previousAutoCommit;
        try
          { connection.setAutoCommit(false);
            // Delete old group entries
            try (PreparedStatement pstmt = connection.prepareStatement(deleteQuery))
              { pstmt.setInt(1, oldLeader);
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
            //forceSync(groupMembers);//joins this txn

            // -- COMMIT TRANSACTION --
            if (!transactionWasAlreadyRunning)
              connection.commit();
            newGroup = new AbstractMap.SimpleEntry<>(newLeader, groupMembers);
          }
        catch (SQLException e)
          { // -- ROLLBACK TRANSACTION --
            if (!transactionWasAlreadyRunning)
              connection.rollback();
            throw e;
          }
        finally
            { connection.setAutoCommit(previousAutoCommit);
            }
        return newGroup;
      }

    /**
     * Filters a map of groups to include only those where the size of the group falls withing
     * the specified range, inclusive.
     *
     * @param groups  HashMap containing the groups to filter
     * @param minMax permitted range for group sizes
     * @return hash containing groups whose size is within the specified range, inclusive.
      */
    Map<Integer, List<Integer>> filterGroupsBySize(Map<Integer,
                                                   List<Integer>> groups,
                                                   RangeInt minMax)
      {
        Map<Integer, List<Integer>> filteredGroups = new HashMap<>();
        if (minMax == null || minMax == DEFAULT_SIZE_RANGE)
          return groups;
        for (Map.Entry<Integer, List<Integer>> entry : groups.entrySet())
          { int           leader    = entry.getKey();
            List<Integer> members   = entry.getValue();
            int           groupSize = members.size();
            if (minMax.inRange(groupSize))
              { filteredGroups.put(leader, members);
              }
          }
        return filteredGroups;
      }

    /**
     * Filters a map of groups to include only those where all members are in a specific album or
     * its descendants.
     * @param groups        A map of all groups to be filtered.
     * @param rootAlbumPath The relative path of the album to use as the root for filtering.
     * @return A new map containing only the groups that are within the specified album scope.
     */
     Map<Integer, List<Integer>> filterGroupsByAlbum(Map<Integer, List<Integer>> groups,
                                                            String rootAlbumPath) throws SQLException
      { // 1. Get the IDs of all albums within the specified scope (the root album and its
        // descendants).
        testOutput("Filtering groups to album '" + rootAlbumPath + "' and its descendants" +
                        ".");
        Set<Integer> allowedAlbumIds = getScopedAlbumIds(rootAlbumPath);
        if (allowedAlbumIds.isEmpty())
          { output("Warning: Could not find album or descendants for path '" + rootAlbumPath + "'. No groups will be processed.");
            return new HashMap<>();
          }

        // 2. collect only the groups which are in the allowed albums
        Map<Integer, List<Integer>> filteredGroups = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> entry : groups.entrySet())
          { int           leader  = entry.getKey(); //leader
            List<Integer> members = entry.getValue();//members
            if (isGroupInAlbumScope(members, allowedAlbumIds))
              { filteredGroups.put(leader, members);
              }
          }
        return filteredGroups;
      }

    /**
     * Finds the specified album and all its descendants by path, returning their collective IDs.
     * As per the specification, the album hierarchy is determined by the relativePath string.
     * An album is considered a descendant if its path starts with the root album's path.
     * Read-only w.r.t DB, does not wrap work in txn.
     * @param albumPath The relative path of the starting album (e.g., "/2024").
     * @return A set of all album IDs for the given album and its descendants.
     */
    protected Set<Integer> getScopedAlbumIds(String albumPath) throws SQLException
      { Set<Integer> albumIds = new HashSet<>();
        // Use a LIKE query to find all albums whose path starts with the root path.
        // This is more efficient than fetching all albums and checking them in Java.
        String query = "SELECT id, relativePath FROM Albums WHERE relativePath like ? ";// escape ? ";
        String escape = "|";
        // The pattern albumPath + '%' will match the root album and all its children.
        try (PreparedStatement pstmt = connection.prepareStatement(query))
          { //albumPath=albumPath.replaceAll("_",escape+"_"); //"_" is an SQL wildcard like RegEx "."
            pstmt.setString(1, albumPath + "%");//allows any suffixes to path
            //pstmt.setString( 2, escape);
            testOutput("Query: " + pstmt);
            try (ResultSet rs = pstmt.executeQuery())
              { while (rs.next())
                  { albumIds.add(rs.getInt("id"));
                    testOutput("Found album " + rs.getInt("id") + " with path " + rs.getString(
                    "relativePath"));
                  }
              }
            output("Found " + albumIds.size() + " albums at " + albumPath);
          }
        return albumIds;
      }

    /**
     * Checks if all images in a group belong to a set of allowed album IDs.
     * Operation is Read-only w.r.t DB and does not wrap its work in txn.
     * @param groupMembers    A list of image IDs in the g
     * @param allowedAlbumIds A set of album IDs that are in scope.
     * @return true if all images are in scope, false otherwise.
     */
    protected boolean isGroupInAlbumScope(List<Integer> groupMembers,
                                        Set<Integer> allowedAlbumIds) throws SQLException
      {
        if (groupMembers.isEmpty())
          { return true; //??I will consider the empty list of image ids to always be in scope??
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
     * @param groups     the selected groups, passed as a map of group leaders to members.
     * @param parsedArgs The parsed command-line arguments.
     */
    protected int replaceLeaderOfAllGroups(Map<Integer, List<Integer>> groups,//Map (leader -> listOfMembers); all are member id's
                                  ParsedArguments parsedArgs)
      { int modifiedGroups = 0;
        //RecursiveParser.SelectGroupsClause selector = parsedArgs.getSelectClause();
        //over all Entry objects of set:
        for (Map.Entry<Integer, List<Integer>> groupEntry : groups.entrySet()) //over all Entry objects of set
          { int oldLeader = groupEntry.getKey();
            testOutput("Processing group: " + groupToString(groupEntry));
            try
              { int newLeader = getNewLeader(groupEntry.getValue(), parsedArgs);
                if (newLeader >=0 && newLeader != oldLeader)
                  { groupEntry = replaceGroupLeader(groupEntry, newLeader);
                    testOutput("Resulting group " + groupToString(groupEntry) + " with new leader");
                    modifiedGroups++;
                  }
                else
                  { testOutput("New leader would be same as old; do nothing.");
                  }
              } catch (SQLException e)
              { output("Database group update failure: " + e.getMessage());
                System.exit(-1);
              }
          }//end of groups loop
        output("Modified " + modifiedGroups + " groups");
        return modifiedGroups;
      }


    protected  void listGroups(Map<Integer, List<Integer>> groups) throws SQLException
      { int memberCount = 0;
        int tagCount = 0;
        int groupCount = groups.entrySet().size();
        for (Map.Entry<Integer, List<Integer>> group : groups.entrySet())
        { int leader = group.getKey();
          output(String.format(      "Leader: [%d] %s",leader,getImagePath(leader)));
          memberCount++;
          tagCount += listTagSet(             "              ",leader);
          //this is coded so that if ever remove leader from member list, still correct.
          for (int member : group.getValue())
            { if (member != leader)
              { output(String.format("        [%d] %s", member, getImagePath(member)));
                tagCount +=  listTagSet(       "              ",member);
                memberCount++;
              }
            }
        }
        output(String.format("Listed %d groups with total of %d members and %d tags.",
                             groupCount, memberCount, tagCount));
      }

    protected int listTagSet(String prefix,int imageId) throws SQLException
      { TagSet tagSet = getImageTags(imageId);
        for (Tag tag : tagSet)
          { //output(String.format("%s tid:%d pid:%d  %s",prefix,tag.id(),tag.parentId(),tag.name()));
            output(String.format("%s pid:%d tid:%d  %s",prefix,tag.parentId(),tag.id(),tag.name()));
          }
        return tagSet.size();
      }
    protected  void unifyLabels(Map<Integer, List<Integer>> groups,
                                   ParsedArguments parsedArgs)
      {


      }
    protected void unifyTags(Map<Integer, List<Integer>> groups,
                             ParsedArguments parsedArgs)
      {
        throw new IllegalStateException("NYI");
      }
    /**
     * For each group identified by their groups, make the group tags all the same.
     * This method can modify group member tags in the following ways:
     * <li>Set all members of the group to have the
     * same tags as the leader;</li>
     * <li>Make all tags of the groups
     * be the intersection of original tags of the group;
     * </li>
     * <Li>Make all tags of the groups be the union of original tags of the group;</Li>
     * <p>In all cases above, we are talking about "logical" tags, i.e nodes of the tag tree
     * implied by the <code>Tags</code> table.  See the <code>Tags</code> class for more info.
     *
     * @param groups     map of groups whose tags will be unified.
     * @param parsedArgs The parsed command-line arguments which contain the selector which
     *                   will be used to unify the tags.
     * @return count of modified groups.
     * @throws SQLException If there is a database error.
     */
    protected int unifyAllGroupTags(Map<Integer, List<Integer>>  groups,
                                    ParsedArguments              parsedArgs)
                          throws SQLException
      { Keyword  keyword = parsedArgs.getTagsUnifyBy();
        if (keyword == null) // no tag unification requested.
          { return 0;
          }
        ArrayList<Integer> modifiedImages = new ArrayList<>();
        testOutput(String.format("start Unify tags for %d groups",groups.size()));
       //Iterate over each entr (containin leader & group) in groups map
        for (Map.Entry<Integer, List<Integer>> groupEntry : groups.entrySet())
          { int leaderImageId = groupEntry.getKey();
            TagSet unifiedTags = computeUnifiedTagsForGoupList(leaderImageId,
                                                               groupEntry.getValue(),//group members list
                                                               parsedArgs);
            // for each image in the groups, re-write it's tags to be the unified tags
            for (int memberImageId : groupEntry.getValue())
              { boolean modified = replaceImageTags(memberImageId,
                                                    unifiedTags,
                                                    groupEntry.getKey());//transactional
                if (modified)
                  modifiedImages.add(memberImageId);//keep track images whose tags changed.
              } //end of images in group loop
          }//end of groups in hash entry

        if (!modifiedImages.isEmpty())
          { forceSync(modifiedImages);//transactional
            // todo: might be able to add the tags in raplaceImageTags()
          }

        output(String.format("Unified tags in %d groups: %d tags removed, %d tags added, %d images re-tagged.\n",
                             groups.size(), tagsDeletedCount, tagsAddedCount, imagesReTaggedCount));
        return imagesReTaggedCount;
      }

    /**
     * Creates a new top-level tag with the specified name if it does not yet exist,
     * and associates it with each image in the provided list.
     *  The operation wraps its work in a transaction if a transaction is not already running.
     *
     * @param tagName  The name of the tag to create/associate.
     * @param imageIds The list of image IDs.
     * @return The ID of the tag.
     * @throws SQLException If a database error occurs.
     */
    protected int createAndAssociateTag(String tagName, List<Integer> imageIds) throws SQLException
      { if (imageIds == null || imageIds.isEmpty())
        { return -1; }
        //start txn
        boolean previousAutoCommit = connection.getAutoCommit();
        boolean transactionAlreadyRunning = !previousAutoCommit;
        connection.setAutoCommit(false);

        int tagId = assureTopLevelTagExists(tagName);

        String associateQuery = "INSERT OR IGNORE INTO ImageTags (imageid, tagid) VALUES (?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(associateQuery))
          { for (int imageId : imageIds)
              { pstmt.setInt(1, imageId);
                pstmt.setInt(2, tagId);
                pstmt.addBatch();
              }
            pstmt.executeBatch();
            if (!transactionAlreadyRunning)
              connection.commit();
            testOutput("Associated tag '" + tagName + "' with " + imageIds.size() + " images.");
          }
        catch (SQLException e)
          { if (!transactionAlreadyRunning)
              connection.rollback();
            throw e;
          }
        finally
          { connection.setAutoCommit(previousAutoCommit);
          }

        return tagId;
      }
    /**
     * Assures that a tag with name tagName and parentId = 0 exists; if not creates one.
     * Assumes it is inside a transaction
     * @param tagName
     * @return the id of the tag with this name.
     * @throws SQLException
     */
    private int assureTopLevelTagExists(String tagName) throws SQLException
      {//fixme: turn this into a quasi-transaction.
        //look for a top level tag with "tagName".
        int tagId = -1;
        String selectQuery = "SELECT id FROM Tags WHERE name = ? AND pid = 0";
        try (PreparedStatement pstmt = connection.prepareStatement(selectQuery))
          { pstmt.setString(1, tagName);
            try (ResultSet rs = pstmt.executeQuery())
              { if (rs.next())
                  { tagId = rs.getInt("id");
                  }
              }
          }

        //create one if not found
        if (tagId == -1)
          { String insertQuery = "INSERT INTO Tags (pid, name) VALUES (0, ?)";
            try (PreparedStatement pstmt = connection.prepareStatement(insertQuery, Statement.RETURN_GENERATED_KEYS))
              { pstmt.setString(1, tagName);
                pstmt.executeUpdate();
                try (ResultSet rs = pstmt.getGeneratedKeys())
                  { if (rs.next())
                      { tagId = rs.getInt(1);
                        testOutput("Created new top-level tag: " + tagName + " (id=" + tagId + ")");
                      }
                  }
              }
          }
        return tagId;
      }

    /**
     * Updates the tags associated with an image in the database.
     * Removes all ImageTags entries referring to Image with Key memberImageId
     * Inserts a new set of ImageTags entries based on the unifiedTags.
     *  The operation wraps its work in a new transaction if a transaction is not already running.
     *  Thus the deletion and insertion are atomic.
     *
     * @param memberImageId The ID of the image whose tags are being updated.
     * @param unifiedTags   Definitions of new tags to replace the old.  This argument is a
     *                      hash set of linked lists of tags .
     *                      The list represents the path to the replacement tag(s).  Only the
     *                      last path element need be updated.  The rest of the path is implied by
     *                      the tag tree defined in the Tags table by following parent links.
     * @param groupId  The id of the group leader.
     * @return    True iff a tag of this image was modified.
     * @throws SQLException If there is a database error.
     */
    protected boolean replaceImageTags(int memberImageId, TagSet unifiedTags, int groupId) throws SQLException
        { boolean tagsModified = false;
          boolean previousAutoCommit = connection.getAutoCommit();
          boolean transactionAlreadyRunning = !previousAutoCommit;
          connection.setAutoCommit(false);
          try
          { final TagSet currentTags = getImageTags(memberImageId);
            testOutput(String.format("       before replace, image %d of group %d has %d tags: %s",
                                     memberImageId,groupId,currentTags.size(),currentTags));
            // 2. Calculate which tags to DELETE (in current, but not in unified)
            TagSet tagsToDelete = new TagSet(currentTags);
            boolean tagsRemoved = tagsToDelete.removeAll(unifiedTags);

            // 3. Calculate which tags to ADD (in unified, but not in current)
            TagSet tagsToAdd = new TagSet(unifiedTags);
            boolean tagsAdded = tagsToAdd.removeAll(currentTags);

            //todo: could add the sync tag here if tagsRemoved || tagsAdded

            // 4. Batch DELETE the specific tags that are no longer needed
            if (!tagsToDelete.isEmpty())
              { String deleteQuery = "DELETE FROM ImageTags WHERE imageid = ? AND tagid = ?";
                try (PreparedStatement deleteStmt = connection.prepareStatement(deleteQuery))
                  { for (Tag tag : tagsToDelete)
                      { deleteStmt.setInt(1, memberImageId);
                        deleteStmt.setInt(2, tag.id());
                        deleteStmt.addBatch();
                        tagsModified = true;
                      }
                    deleteStmt.executeBatch();
                    testOutput(String.format("     - Removed %d tags from image %d",
                                         tagsToDelete.size(), memberImageId));
                  }
              }

            // 5. Batch INSERT the specific tags that are new
            if (!tagsToAdd.isEmpty())
              { String insertQuery = "INSERT INTO ImageTags (imageid, tagid) VALUES (?, ?)";
                try (PreparedStatement insertStmt = connection.prepareStatement(insertQuery))
                  { for (Tag tag : tagsToAdd)
                      { insertStmt.setInt(1, memberImageId);
                        insertStmt.setInt(2, tag.id());
                        insertStmt.addBatch();
                        tagsModified = true;
                      }
                    insertStmt.executeBatch();
                    testOutput(String.format("     + Added %d tags to image %d", tagsToAdd.size(), memberImageId));
                  }
              }
//            if (tagsModified )
//              { ArrayList<Integer> memberImageIds = new ArrayList<>();
//                memberImageIds.add(memberImageId);
//                forceSync(memberImageIds);
//              }
            if (!transactionAlreadyRunning)
              connection.commit();
            //currentTags = getImageTags(memberImageId);
            //testOutput(String.format("       after replace, found %d tags for image %d: %s",currentTags.size(),memberImageId,currentTags));
            if (!tagsModified)
              { testOutput(String.format("     = Tags for image %d are already correct. No changes needed.", memberImageId));
              }
            else
              { tagsDeletedCount    += tagsToDelete.size();
                tagsAddedCount      += tagsToAdd.size();
                imagesReTaggedCount += 1;
              }
            testOutput(String.format("       after  replace, image %d of group %d has %d tags: %s",
                                     memberImageId,groupId,currentTags.size(),currentTags));
          }
        catch (SQLException e)
          { if (!transactionAlreadyRunning)
              connection.rollback();
            output("SqlException during tag replacement: " + e.getMessage());
            throw e;
          }
        finally
          { connection.setAutoCommit(previousAutoCommit);
          }
        return tagsModified;
        }

    /** This method makes digikam think the specified images need to be synchronized
     * with the file system.  It does so by setting the image's modification date in Images table into the future (1. yr).
     * Conseqently, next time digikam starts, it will see that the image date in the DB is "more recent"
     * than the image date in the file system, and it will flag this image for synchronization.
     * <p></p><i><b>Atomic.</b></i>
     * @param imageIds List of imageId whose Images rows modification date will be pushed into future.
     * @throws SQLException if update fails.
     */
      protected void forceSync(List<Integer> imageIds)
                              throws SQLException
        { createAndAssociateTag("SyncRequired", imageIds);

          //Date syncDate = addToDate(new Date(),  Duration.ofDays(365));
          //setImageTimeStamp(imageIds, syncDate, 1);
        }
    /**
     * Given a list of imageId's, updates modification date of each row whose imageId is in the list
     * and sets status = 1, meaning the record has been modified.
     * The operation wraps its work in a new transaction if a transaction is not already running.
     *
     * @param imageIds         List of ids for Images rows whose modificationDate is to be set.
     * @param modificationDate The new modification date.
     * @param status           new status value for the row
     * @throws SQLException if the operation fails.
     */
    protected void setImageTimeStamp(List<Integer> imageIds,
                                     Date modificationDate,
                                     int status) throws SQLException
      { if (imageIds == null || imageIds.isEmpty())
          return;

        // digiKam 8.x expects ISO8601 format: YYYY-MM-DDTHH:MM:SS
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS");
        sdf.setTimeZone(TimeZone.getDefault());
        String formattedDate = sdf.format(modificationDate);

        String query = "UPDATE Images SET modificationDate = ?, status = ? , uniqueHash = NULL WHERE id = ?";

        boolean previousAutoCommit = connection.getAutoCommit();
        boolean transactionAlreadyRunning = !previousAutoCommit;
        try (PreparedStatement pstmt = connection.prepareStatement(query))
          { if (previousAutoCommit)
              { connection.setAutoCommit(false);
              }

            for (Integer id : imageIds)
              { pstmt.setString(1, formattedDate);
                pstmt.setInt(2, status);
                pstmt.setInt(3, id);
                pstmt.addBatch();
              }

            pstmt.executeBatch();

            if (!transactionAlreadyRunning)
              { connection.commit();
              }

            output("Successfully updated " + imageIds.size() + " image modification dates.");
          } catch (SQLException e)
          { if (!transactionAlreadyRunning)
              { connection.rollback();
              }
            output("Database error during forceSync: " + e.getMessage());
            throw e;
          } finally
          { if (previousAutoCommit)
              { connection.setAutoCommit(true);
              }
          }
      }

    /** Adds an Interval to a Date.
     *
     * @param date      The initial date
     * @param interval  Inteval to add
     * @return          Date = initialDate + Interval.
     */
    protected Date addToDate(Date date, Duration interval)
      { Instant instant = date.toInstant();
        Instant newInstant = instant.plus(interval);
        return Date.from(newInstant);
      }

    /**
     * makes all ratings to be the same within each group passed in.
     * @param groups  The hash entry containing a list of group leaders.
     * @param parsedArgs Controls how the group-wide rating is selected.
     * @return The number of images whose rating was modified.
     * @throws SQLException DB being DB
     */
    protected int unifyAllGroupRatings(Map<Integer, List<Integer>> groups, //list of members in group
                                        ParsedArguments parsedArgs)
                                        throws SQLException
      { Keyword keyword = parsedArgs.getRatingsUnifyBy();

        int replacedRatingCount = 0;
        if (keyword == null)
          {return 0; }
        for (Map.Entry<Integer, List<Integer>> groupEntry : groups.entrySet())
          { int leader = groupEntry.getKey();
            replacedRatingCount += unifyGroupRatings(leader, groupEntry.getValue(), keyword);
          }
        System.out.println(String.format("Replaced ratings of %d images.",replacedRatingCount));
        return replacedRatingCount;
      }

    protected int unifyGroupRatings(int leader,
                                    List<Integer> group, //list of members in group
                                    Keyword keyword)
                                  throws SQLException
      { Map<Integer, ArrayList<Integer>> ratingsBuckets = new HashMap<>();
        int leaderRating   = getImageIdsByRating(leader, group, ratingsBuckets);//populates buckets, identifies leader
        // find highes & lowest ratings
        int highestRating = Integer.MIN_VALUE;
        int lowestRating  = Integer.MAX_VALUE;
        for (int rating : ratingsBuckets.keySet())//find highest & lowest rating
          { if (!ratingsBuckets.get(rating).isEmpty())
              { if (rating > highestRating)  { highestRating = rating;}
                if (rating < lowestRating)   { lowestRating  = rating;}
              }
          }

        int chosenRating = Integer.MIN_VALUE;
        //remove imageId's that do not have to be changed from buckets.
        //will update the rest.
        switch (keyword)
          { case RATINGS_UNIFIED_BY_HIGHEST:
              { ratingsBuckets.get(highestRating).clear();
                chosenRating = highestRating;
                testOutput(String.format("Group[%6d] highest rating is %d",leader,highestRating));
                break;
              }
            case RATINGS_UNIFIED_BY_LOWEST:
              { ratingsBuckets.get(lowestRating).clear();
                chosenRating = lowestRating;
                testOutput(String.format("Group[%6d] lowest rating is %d",leader,lowestRating));
                break;
              }
            case RATINGS_UNIFIED_BY_LEADER:
              { ratingsBuckets.get(leaderRating).clear();
                chosenRating = leaderRating;
                testOutput(String.format("Group leader[%6d] rating %d will be used for all members",leader,leaderRating));
                break;
              }
            default:
              { throw new IllegalArgumentException("Unknown rating selector: "
                                                   + keyword + " in unifyTags");
              }
          }

        int replacedRatingCount = replaceImageRating(ratingsBuckets, chosenRating);
        if (replacedRatingCount > 0)
          { testOutput(String.format("   Replaced %d images with rating %d",
                                 replacedRatingCount, chosenRating));
          }
        else
          { testOutput(String.format("      All image ratings are already %d.",chosenRating));
          }
        return replacedRatingCount;
      }

    /**
     * Replaces the rating of all images in the group with the specified rating.
     *  The operation wraps its work in a new transaction if a transaction is not already running.
     * @param ratingsBuckets
     * @param newRating
     * @return
     * @throws SQLException
     */
    protected int replaceImageRating(Map<Integer, ArrayList<Integer>> ratingsBuckets,
                                      int newRating)
                                      throws SQLException
      { //update all remaining buckets with the chosen rating
        int replacedImageCount = 0;
        int replacedRatingCount = 0;
        ArrayList<Integer> modifiedImageIds = new ArrayList<>();
        String insertQuery  = "UPDATE ImageInformation SET rating = ? WHERE imageid = ?";
        boolean previousAutoCommit = connection.getAutoCommit();
        boolean transactionAlreadyRunning = !previousAutoCommit;
        try
          { connection.setAutoCommit(false);// -- BEGIN TRANSACTION --
            try (PreparedStatement pstmt = connection.prepareStatement(insertQuery))
              { for (int rating : ratingsBuckets.keySet())
                  { replacedRatingCount++;
                    for (int imageId : ratingsBuckets.get(rating))
                      { pstmt.setInt(1, newRating);
                        pstmt.setInt(2, imageId);
                        pstmt.addBatch();
                        replacedImageCount++;
                        output(String.format("     replace rating of image %d from %d to %d",
                          imageId, rating, newRating));
                      }
                   modifiedImageIds.addAll(ratingsBuckets.get(rating));
                  }
                pstmt.executeBatch();
                forceSync(modifiedImageIds);//joins this txn
                if (!transactionAlreadyRunning)
                  connection.commit();// -- COMMIT TRANSACTION --
              }
            catch (SQLException e)
              { if (!transactionAlreadyRunning)
                  connection.rollback(); // -- ROLLBACK TRANSACTION --
                throw e;
              }
            finally
              { connection.setAutoCommit(previousAutoCommit);
              }
          }
          catch (SQLException e)
            { output("SqlException: " + e.getMessage());
              throw e;
            }
        //output(String.format("replaced %d ratings in %d images",
        //                     replacedRatingCount,replacedImageCount));
        return replacedImageCount;
      }
    /**
     * Returns a "histogram" of imageId's by rating.
     * Operati0n is read-only w.r.t DB and does not wrap work in txn.
     *
     * @param leader
     * @param group
     * @param ratingsBuckets
     * @return
     * @throws SQLException
     */
    private int getImageIdsByRating(int leader,
                                     List<Integer> group,
                                     Map<Integer, ArrayList<Integer>> ratingsBuckets)
                                    throws SQLException
      { int leaderRating = Integer.MIN_VALUE;
        String imageIdPlaceholders = String.join(",",
                                                 Collections.nCopies(group.size(), "?"));
        String imageInfoRatingsQuery = "SELECT imageid, rating FROM ImageInformation "
                                       +"WHERE imageid IN (" + imageIdPlaceholders + ")";
        //re-intialize arraylist for each leader
        for (int i = -1; i <= 5; i++)
          { ratingsBuckets.put(i, new ArrayList<>());
          }
         try (PreparedStatement pstmt = connection.prepareStatement(imageInfoRatingsQuery))
          { for (int i = 0; i < group.size(); i++)
              { pstmt.setInt(i + 1, group.get(i));
              }

            try (ResultSet rs = pstmt.executeQuery())
              { while (rs.next())
                  { ratingsBuckets.get(rs.getInt("rating")).add(rs.getInt("imageid"));
                    if (rs.getInt("imageid") == leader)
                      { leaderRating = rs.getInt("rating");
                      }
                  }
              }
          }
        if (leaderRating == Integer.MIN_VALUE)
          { throw new SQLException("Could not find leader in group");
          }
        return leaderRating;
      }
    /**
                                                    * Computes the unified tags for a  group.
                                                   */
    protected  TagSet computeUnifiedTagsForGoupList(int leader,
                                                    List<Integer> group, //list of members in group
                                                    ParsedArguments parsedArgs)
                                    throws SQLException
      { Keyword  keyword = parsedArgs.getTagsUnifyBy();
        if (keyword == null)
          {throw new IllegalArgumentException("No tag keyword specified for unifyTags");}
        return computeGroupUnifiedTags(leader, group, keyword);
    }

    /**
     * Computes a group's unified tags.
     * @param leader The imageId of the group leader
     * @param group  A list of imageId's for all the members
     * @param keyword Indicates how unified tags are to be computed.
     *                Can simply take the leader's tags, or the union of all tags,
     *                or the intersection of all tags.
     * @return A TagSet representing the unified tags.
     * @throws SQLException SQL error, if any
     */
    TagSet computeGroupUnifiedTags(int leader, List<Integer> group,
                                       Keyword keyword)
                                      throws SQLException
      { TagSet  unifiedTags = getImageTags(leader);//this is sufficient if just want leader tags.
        testOutput(String.format("   Unify group %d (size=%d) using %s",leader,group.size(),keyword));
        testOutput(String.format("       (leader=%d) *current* tags[%d]%s",leader,unifiedTags.size(),unifiedTags));
        //in the other cases, gotta do some work
        if (keyword != Keyword.TAGS_UNIFIED_BY_LEADER)
          {// return union or intersection of all tags as unified tags
            for (int memberImageId : group)
              { //for each group member image, get the all the tags.
                TagSet tagSet = getImageTags(memberImageId);
                testOutput(String.format("       (member=%d) *current* tags[%d]%s",memberImageId,tagSet.size(),tagSet));
                switch (keyword)
                  { case TAGS_UNIFIED_BY_UNION:
                      unifiedTags.union(tagSet); //add any missing
                      break;
                    case TAG_UNIFIED_BY_INTERSECTION:
                      unifiedTags.intersect(tagSet);// keep only what is in intersection
                      break;
                    default:
                      throw new IllegalArgumentException("Unknown tag selector: "
                                                         + keyword + " in unifyTags");
                  }
              } //end of loop over all group member images
          }
       testOutput(String.format("       (leader=%d) *unified* tags[%d]%s).",
                             leader,unifiedTags.size(),unifiedTags));
       return unifiedTags;
      }


    /**
     * Entry point for processing from a command line.
     *
     * @param args
     *
     *
     */

    public static void main(String[] args)
      { if (isJUnitTest())
        testOutput("Running in JUnit test mode");
        if (args.length < 2)
          { output("Usage: java -jar GroupNormalizer.jar <db_path> {select <selectors>...}{<action> [qualifiers...]}");
            output(RecursiveParser.help());
            return;
          }
       output("args list: "+Arrays.toString(args));
       ParsedArguments parsedArgs = null;
       try {parsedArgs = (new RecursiveParser()).parse(args);}
       catch (IllegalArgumentException e)
          { System.err.println("Argument parsing error: " + e.getMessage());
            e.printStackTrace();
            return;
          }
        output("\nStarting GroupNormalizer " + Arrays.toString(args));
        normalize(parsedArgs);
      }
    public static String conditionPath(String path, String escape)
      { return path.replaceAll("_","|_");
      }

    /**
     * This is a template for "quasi-nested" transactions.
     * If there is no transaction currently running, method will wrap its work in a
     * transaction.  If there is a transaction running, commit() and rollback() are suppressed so
     * that this method does not inadvertently terminate the "parent" transaction.  The effect is to
     * piggy-back work performed here into the "parent" transaction.
     * In either case, the autoCommit state is restored to its original value
     * before the method returns.
     *
     * @throws SQLException
     */
    public void sqlTemplateMethod() throws SQLException
      { //Capture the TXN state and determine if we are already in a transaction
        boolean previousAutoCommit        = connection.getAutoCommit();
        boolean transactionAlreadyRunning = !previousAutoCommit;
        connection.setAutoCommit(false);//set autoCommit to false start txn and make all
                                        // operations atomic
        try
          {
            // --- DATABASE WORK HERE ---
            // (PreparedStatement, executeUpdate, etc.)

            //ONLY commit if we are the one who started this transaction
            if (!transactionAlreadyRunning)
              { connection.commit();
              }
          }
        catch (SQLException e)
          { // ONLY roll back if we are the one who started this transaction
            if (!transactionAlreadyRunning)
              { connection.rollback();
              }
            throw e; // Rethrow so the caller knows it failed
          }
        finally
          { // 5. Restore the connection to its original state
            connection.setAutoCommit(previousAutoCommit);
          }
    }


  }
