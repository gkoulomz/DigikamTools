package com.koulomzin.libdigikamtools;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.koulomzin.libdigikamtools.GroupSelector;
import com.koulomzin.libdigikamtools.GroupLeaderSelector;
import com.koulomzin.libdigikamtools.Attribute;
import com.koulomzin.libdigikamtools.AttributeSelector;

/**
 * Unit tests for the ArgumentParser class.
 */
public class ArgumentParserTest {
    
   // the following definitions allow me to change spelling and naming without breaking the tests 
    private static String groupLeaderSelectorKwd = "group";
    private static String selectKwd = "select";
    private static String tagKwd = "tag";
    private static String labelKwd = "label";
    private static String ageKwd = "age";
    private static String sizeKwd = "size";
    private static String extensionKwd = "extension"; 
    private static String albumKwd = "album";
    private static String leaderKwd = "leader";
    private static String intersectionKwd = "intersection";
    private static String unionKwd = "union";
    private static String oldestKwd = "oldest";
    private static String newestKwd = "newest";
    private static String largestKwd = "largest";
    private static String smallestKwd = "smallest";
    private static String minKwd = "min";
    private static String maxKwd = "max";

    
    // --- GroupLeaderSelector Tests ---

    @Test
    public void testParse_GroupLeaderSelector_AgeOldest() {
        String[] args = {"/db/path", groupLeaderSelectorKwd, ageKwd, oldestKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.GROUP_LEADER_SELECTOR, parser.getAction());
        assertNotNull(parser.getGroupLeaderSelector());
        assertEquals(GroupLeaderSelector.MIN_MAX.MAX, parser.getGroupLeaderSelector().getByAge());
        assertNull(parser.getGroupLeaderSelector().getBySize());
        assertNull(parser.getGroupLeaderSelector().getByExtension());
    }

    @Test
    public void testParse_GroupLeaderSelector_AgeNewest() {
        String[] args = {"/db/path", groupLeaderSelectorKwd, ageKwd, newestKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.GROUP_LEADER_SELECTOR, parser.getAction());
        assertNotNull(parser.getGroupLeaderSelector());
        assertEquals(GroupLeaderSelector.MIN_MAX.MIN, parser.getGroupLeaderSelector().getByAge());
    }

    @Test
    public void testParse_GroupLeaderSelector_SizeLargest() {
        String[] args = {"/db/path", groupLeaderSelectorKwd, sizeKwd, largestKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.GROUP_LEADER_SELECTOR, parser.getAction());
        assertNotNull(parser.getGroupLeaderSelector());
        assertEquals(GroupLeaderSelector.MIN_MAX.MAX, parser.getGroupLeaderSelector().getBySize());
    }

    @Test
    public void testParse_GroupLeaderSelector_SizeSmallest() {
        String[] args = {"/db/path", groupLeaderSelectorKwd, sizeKwd, smallestKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.GROUP_LEADER_SELECTOR, parser.getAction());
        assertNotNull(parser.getGroupLeaderSelector());
        assertEquals(GroupLeaderSelector.MIN_MAX.MIN, parser.getGroupLeaderSelector().getBySize());
    }

    @Test
    public void testParse_GroupLeaderSelector_Extension() {
        String[] args = {"/db/path", groupLeaderSelectorKwd, extensionKwd, "jpg,png,gif"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.GROUP_LEADER_SELECTOR, parser.getAction());
        assertNotNull(parser.getGroupLeaderSelector());
        assertEquals("jpg,png,gif", parser.getGroupLeaderSelector().getByExtension());
    }

    // --- Select Action Tests ---

    @Test
    public void testParse_Select_SizeMin() {
        String[] args = {"/db/path", selectKwd, sizeKwd, minKwd + "=10"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals(Integer.valueOf(10), parser.getGroupSelector().getMinGroupSize());
        assertEquals(Integer.MAX_VALUE,  parser.getGroupSelector().getMaxGroupSize().intValue());
        assertEquals("getSubAlbum() did not return null",null,parser.getGroupSelector().getSubAlbum());
    }

    @Test
    public void testParse_Select_SizeMax() {
        String[] args = {"/db/path", selectKwd, sizeKwd, maxKwd + "=100"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals(Integer.valueOf(100), parser.getGroupSelector().getMaxGroupSize());
        assertEquals(Integer.valueOf(0), parser.getGroupSelector().getMinGroupSize());
    }

    @Test
    public void testParse_Select_SizeMinMax() {
        String[] args = {"/db/path", selectKwd, sizeKwd, minKwd + "=10", maxKwd + "=100"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals(Integer.valueOf(10), parser.getGroupSelector().getMinGroupSize());
        assertEquals(Integer.valueOf(100), parser.getGroupSelector().getMaxGroupSize());
    }

    @Test
    public void testParse_Select_SizeMaxMin_OrderInvariant() {
        String[] args = {"/db/path", selectKwd, sizeKwd, maxKwd + "=100", minKwd + "=10"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals(Integer.valueOf(10), parser.getGroupSelector().getMinGroupSize());
        assertEquals(Integer.valueOf(100), parser.getGroupSelector().getMaxGroupSize());
    }

    @Test
    public void testParse_Select_Album() {
        String[] args = {"/db/path", selectKwd, albumKwd, "/path/to/some/album"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals("/path/to/some/album", parser.getGroupSelector().getSubAlbum());
        assertEquals(0,parser.getGroupSelector().getMinGroupSize().intValue());
        assertEquals(Integer.MAX_VALUE, parser.getGroupSelector().getMaxGroupSize().intValue());
    }

    @Test
    public void testParse_Select_SizeAndAlbum() {
        String[] args = {"/db/path", selectKwd, sizeKwd, minKwd + "=5", maxKwd + "=50", albumKwd, "/my/album"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals(Integer.valueOf(5), parser.getGroupSelector().getMinGroupSize());
        assertEquals(Integer.valueOf(50), parser.getGroupSelector().getMaxGroupSize());
        assertEquals("/my/album", parser.getGroupSelector().getSubAlbum());
    }

    @Test
    public void testParse_Select_AlbumAndSize_OrderInvariant() {
        String[] args = {"/db/path", selectKwd, albumKwd, "/my/album", sizeKwd, minKwd + "=5", maxKwd + "=50"};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.SELECT, parser.getAction());
        assertNotNull(parser.getGroupSelector());
        assertEquals(Integer.valueOf(5), parser.getGroupSelector().getMinGroupSize());
        assertEquals(Integer.valueOf(50), parser.getGroupSelector().getMaxGroupSize());
        assertEquals("/my/album", parser.getGroupSelector().getSubAlbum());
    }


    // --- TagSelector Tests ---

    @Test
    public void testParse_TagSelector_Leader() {
        String[] args = {"/db/path", tagKwd, leaderKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.TAG_SELECTOR, parser.getAction());
        assertNotNull(parser.getTagSelector());
        assertEquals(Attribute.LEADER, parser.getTagSelector().getAttribute());
    }

    @Test
    public void testParse_TagSelector_Intersection() {
        String[] args = {"/db/path", tagKwd, intersectionKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.TAG_SELECTOR, parser.getAction());
        assertNotNull(parser.getTagSelector());
        assertEquals(Attribute.INTERSECTION, parser.getTagSelector().getAttribute());
    }

    @Test
    public void testParse_TagSelector_Union() {
        String[] args = {"/db/path", tagKwd, unionKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.TAG_SELECTOR, parser.getAction());
        assertNotNull(parser.getTagSelector());
        assertEquals(Attribute.UNION, parser.getTagSelector().getAttribute());
    }

    // --- LabelSelector Tests ---

    @Test
    public void testParse_LabelSelector_Leader() {
        String[] args = {"/db/path", labelKwd, leaderKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.LABEL_SELECTOR, parser.getAction());
        assertNotNull(parser.getLabelSelector());
        assertEquals(Attribute.LEADER, parser.getLabelSelector().getAttribute());
    }

    @Test
    public void testParse_LabelSelector_Intersection() {
        String[] args = {"/db/path", labelKwd, intersectionKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.LABEL_SELECTOR, parser.getAction());
        assertNotNull(parser.getLabelSelector());
        assertEquals(Attribute.INTERSECTION, parser.getLabelSelector().getAttribute());
    }

    @Test
    public void testParse_LabelSelector_Union() {
        String[] args = {"/db/path", labelKwd, unionKwd};
        ArgumentParser parser = new ArgumentParser(args);

        assertEquals(ArgumentParser.Action.LABEL_SELECTOR, parser.getAction());
        assertNotNull(parser.getLabelSelector());
        assertEquals(Attribute.UNION, parser.getLabelSelector().getAttribute());
    }
}
