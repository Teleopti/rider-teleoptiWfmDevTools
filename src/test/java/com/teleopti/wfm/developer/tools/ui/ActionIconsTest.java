package com.teleopti.wfm.developer.tools.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ActionIconsTest {

    @Test
    void resolvesBuiltInIconsByName() {
        assertNotNull(ActionIcons.builtIn("AllIcons.Actions.Execute"));
        assertNotNull(ActionIcons.builtIn("AllIcons.Actions.Compile"));
        assertNotNull(ActionIcons.builtIn("AllIcons.Nodes.Console"));
        // used in the README
        assertNotNull(ActionIcons.builtIn("AllIcons.Providers.SqlServer"));
    }

    @Test
    void unknownBuiltInIconsAreNull() {
        assertNull(ActionIcons.builtIn("AllIcons.Actions.NoSuchIcon"));
        assertNull(ActionIcons.builtIn("AllIcons.NoSuchGroup.Execute"));
        assertNull(ActionIcons.builtIn("AllIcons"));
    }
}
