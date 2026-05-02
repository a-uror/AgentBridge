package com.agentbridge.scanner;

import com.agentbridge.scanner.model.ToolDiff;

import java.util.ArrayList;
import java.util.List;

public class ToolDiffCalculator {

    public ToolDiff calculate(List<String> previousToolNames, List<String> currentToolNames) {
        // Create added list: items in currentToolNames not in previousToolNames
        List<String> added = new ArrayList<>();
        for (String toolName : currentToolNames) {
            if (!previousToolNames.contains(toolName)) {
                added.add(toolName);
            }
        }
        
        // Create removed list: items in previousToolNames not in currentToolNames
        List<String> removed = new ArrayList<>();
        for (String toolName : previousToolNames) {
            if (!currentToolNames.contains(toolName)) {
                removed.add(toolName);
            }
        }
        
        // Create updated list: empty for now (future use)
        List<String> updated = new ArrayList<>();
        
        // Create ToolDiff
        ToolDiff toolDiff = new ToolDiff();
        toolDiff.setAdded(added);
        toolDiff.setRemoved(removed);
        toolDiff.setUpdated(updated);
        toolDiff.setTotal(currentToolNames.size());
        
        return toolDiff;
    }
}

// Made with Bob
