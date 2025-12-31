# Digikam Group Normalizer

A tool for normalizing image groups in the Digikam (digkikam4.db) database.

## Description

`GroupNormalizer` is a class for normalizing digikam image groups. Digikam **groups** are sets of closely related images (e.g. raw, tiff, jpg) grouped together as a single item for the purpose of tagging, rating, etc. 

The **leader** of a group is the representative image which is shown by Digikam when the rest of the group's members are "hidden". While the group is hidden in this manner, any ratings or tags applied to the leader are propagated to all the members. However, it is possible to change the ratings or tags individually, leading to inconsistencies within the group. 

`GroupNormalizer` can change the leadership of groups and/or make the ratings and tags of all group members be the same.

## Features

- **Modify Group Leader:** 
  - By **extension precedence**: defined by a list of extensions provided on the command line.
  - By **file size**: smallest or largest member.
  - By **age**: oldest or newest member.
- **Unify Tags:** 
  - Same as the leader's tags.
  - Union of all members' tags.
  - Intersection of all members' tags.
- **Unify Ratings:**
  - Same as the leader's rating.
  - Lowest rating found in the group.
  - Highest rating found in the group.
- **Scope Filtering:**
  - Limit by **group size** range.
  - Limit by **album subtree**.

## Important Note

**GroupNormalizer changes ONLY database entries.** It **DOES NOT** change anything in the file system. It is your responsibility to make Digikam write the changed attributes out to the image sidecars (or the image files). 

After running the tool:
1. Select all the modified images in Digikam.
2. In the main menu, select **Items** > **Write metadata to file**.
3. Alternatively, use **Album** > **Tools** > **Maintenance** > **Sync data**.
4. As a convenience, GroupNormalizer assigns a top level tag called **SyncRequired** to each image whose tags or ratings have been modified. You can use this tag to select the images whose metadata must be synchronized, and proceed as above. A slightly quicker approach is to simply delete this tag with the tags manager. That will trigger the removal of the tag from all affected images, which will in turn trigger a synchronization.

## Usage

The general form for invoking `GroupNormalizer` is:

```bash
java -jar libDigikamTools.jar <pathToDatabase> <arguments>
```

### Examples

```bash
# Select groups by size and filter by album
java -jar groupNormalizer.jar c:/digikam4.db select size min=3 max=7
java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets"

# Unify tags
java -jar groupNormalizer.jar c:/digikam4.db tag union
java -jar groupNormalizer.jar c:/digikam4.db select album "/2025/2025_08_26/" tag intersection

# Change leader
java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader size=smallest
java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader age=newest
java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader "extension=.cr2,.jpg"

# Unify ratings
java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets" rating leader
java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets" rating lowest

# List groups meeting criteria
java -jar groupNormalizer.jar c:/digikam4.db List
```

## Command Line Syntax (BNF)

```text
commandLine   ::= pathText sp select sp selectClauses sp actionClauses
selectClauses ::= sizeClause
                     | albumClause
                     | sizeClause sp albumClause
                     | albumClause sp sizeClause
sizeClause    ::= size sp groupSizeArgs
groupSizeArgs ::= minClause
                     | maxClause
                     | minClause sp maxClause
                     | maxClause sp minClause
minClause     ::= min=digits
maxClause     ::= max=digits
actionClauses ::= leaderSelectedBy sp leaderSelectClauses
                     | tagsUnifiedBy sp tagUnifyClause
                     | ratingsUnifiedBy sp ratingUnifyClause
                     | list
leaderSelectClauses ::= byAgeClause
                     | bySizeClause
                     | byExtClause
byAgeClause   ::= age=ageArg
ageArg        ::= oldest
                     | newest
byExtClause   ::= extension=pathText
bySizeClause  ::= size=relSizeArg
relSizeArg    ::= largest
                     | smallest
tagUnifyClause::= leader
                     | intersection
                     | union
ratingUnifyClause::= leader
                     | highest
                     | lowest
albumClause   ::= album=pathText
digits        ::= \d+
pathText      ::= quotedText | spaceFreeText
quotedText    ::= "[^"]*" | '[^']*'
sp            ::= \s+
spaceFreeText ::= \S+
```

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
