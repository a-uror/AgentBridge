# IBM Bob Custom Rules and Skills for AgentBridge

This directory contains custom rules and skills that enhance IBM Bob's ability to work with the AgentBridge project.

## Directory Structure

```
.bob/
├── README.md                           # This file
├── rules-code/                         # Rules for Code mode
│   └── agentbridge.md                 # Code-specific patterns and gotchas
├── rules-architect/                    # Rules for Architect mode
│   └── agentbridge.md                 # Architecture decisions and design
├── rules-ask/                          # Rules for Ask mode
│   └── agentbridge.md                 # Q&A knowledge base
└── skills/                             # Custom skills
    ├── agentbridge-troubleshooting.md # Diagnostic and problem-solving
    └── agentbridge-demo-assistant.md  # Live demo guidance
```

## How IBM Bob Uses These Files

### Mode-Specific Rules

When you switch to a specific mode, IBM Bob automatically loads the corresponding rules:

- **Code Mode** (`💻 Code`): Loads `.bob/rules-code/agentbridge.md`
  - Build commands and syntax
  - Code patterns and anti-patterns
  - File editing guidelines
  - Common build/runtime errors

- **Architect Mode** (`🏗️ Architect`): Loads `.bob/rules-architect/agentbridge.md`
  - System architecture diagrams
  - Design principles and decisions
  - Technology choices and rationale
  - Scalability considerations

- **Ask Mode** (`❓ Ask`): Loads `.bob/rules-ask/agentbridge.md`
  - Frequently asked questions
  - Setup and configuration help
  - Troubleshooting guidance
  - Learning resources

### Custom Skills

Skills are loaded across all modes and provide specialized capabilities:

- **Troubleshooting Skill**: Pattern recognition for common errors with step-by-step solutions
- **Demo Assistant Skill**: Guides users through live IBM Bob demonstrations

## What Makes Good Rules?

### ✅ DO Include:
- **Non-obvious patterns** that can't be guessed from standard practices
- **Project-specific gotchas** that cause errors if not followed
- **Critical dependencies** between modules or services
- **Environment-specific requirements** (Java 21, port assignments)
- **Common error patterns** with known solutions

### ❌ DON'T Include:
- Standard language syntax (Java basics, TypeScript fundamentals)
- Generic best practices (use meaningful names, write tests)
- Information easily found in official documentation
- Obvious patterns that follow conventions

## Example: Good vs Bad Rules

### ❌ Bad Rule (Too Generic)
```markdown
## Java Naming Conventions
- Classes should use PascalCase
- Methods should use camelCase
- Constants should use UPPER_SNAKE_CASE
```
*Why bad: This is standard Java convention, not project-specific*

### ✅ Good Rule (Project-Specific)
```markdown
## Maven POM Files
- **XML comments cannot contain `---` (three dashes)** - Use `===` instead
- Child POMs inherit BOM from parent - DO NOT duplicate `<dependencyManagement>` sections
- Quarkus 3.x uses `quarkus-resteasy-reactive-jackson` NOT `quarkus-rest-jackson`
```
*Why good: These are non-obvious gotchas specific to this project's setup*

## How to Update Rules

### When to Add New Rules
1. You discover a non-obvious pattern while working on the project
2. You encounter an error that took time to diagnose
3. You make an architectural decision that should be documented
4. You find a workaround for a known issue

### How to Add Rules
1. Identify the appropriate file:
   - Code patterns → `rules-code/agentbridge.md`
   - Architecture decisions → `rules-architect/agentbridge.md`
   - Q&A content → `rules-ask/agentbridge.md`
   - Error patterns → `skills/agentbridge-troubleshooting.md`

2. Add your rule in the relevant section

3. Follow the existing format:
   ```markdown
   ### Rule Title
   **Context**: When this applies
   **Pattern**: What to do
   **Example**: Code or command example
   **Rationale**: Why this matters
   ```

4. Test that IBM Bob can use the rule effectively

## How to Create New Skills

### Skill Template
```markdown
# Skill Name

## Skill: Brief Description

### Skill Description
Detailed explanation of what this skill enables IBM Bob to do.

---

## Skill Components

### Component 1: Pattern Recognition
**Symptoms**: What to look for
**Diagnosis**: How to identify the issue
**Solution**: How to fix it

### Component 2: Action Steps
**Step 1**: First action
**Step 2**: Second action
**Step 3**: Verification

---

## Usage Examples

### Example 1: Scenario Name
[Show how the skill is used in practice]

---

## Skill Maintenance
When and how to update this skill
```

### Skill Ideas
- **Code Review Skill**: Automated code review checklist
- **Performance Optimization Skill**: Identify and fix performance issues
- **Security Audit Skill**: Check for security vulnerabilities
- **Documentation Generator Skill**: Auto-generate API documentation

## Testing Your Rules

### Manual Testing
1. Switch to the relevant mode
2. Ask IBM Bob a question that should use your rule
3. Verify Bob references the rule in the response
4. Check if the guidance is accurate and helpful

### Example Test Scenarios

**Test Code Rules**:
```
User: "How do I add a new REST endpoint?"
Expected: Bob mentions OpenAPI annotations requirement
```

**Test Architect Rules**:
```
User: "Why is MCP Server separate from Agent Service?"
Expected: Bob explains security isolation and protocol evolution
```

**Test Ask Rules**:
```
User: "What Java version do I need?"
Expected: Bob says Java 21 and explains Byte Buddy compatibility
```

**Test Troubleshooting Skill**:
```
User: "I'm getting a Byte Buddy error"
Expected: Bob diagnoses Java version issue and provides solution
```

## Best Practices

### 1. Keep Rules Focused
Each rule should address one specific pattern or issue. Don't combine multiple unrelated rules.

### 2. Use Clear Examples
Always include code examples or command examples. Show both correct and incorrect patterns.

### 3. Explain the "Why"
Don't just say what to do - explain why it matters. This helps Bob provide better context.

### 4. Update Regularly
As the project evolves, update rules to reflect current practices. Remove obsolete rules.

### 5. Cross-Reference
Link related rules across files. For example, Code rules can reference Architecture decisions.

## Integration with AGENTS.md

The root `AGENTS.md` file provides a quick reference for AI assistants. The `.bob/` directory provides deeper, mode-specific knowledge.

**Relationship**:
- `AGENTS.md`: Quick reference, critical gotchas, build commands
- `.bob/rules-*/`: Detailed patterns, design decisions, comprehensive guidance
- `.bob/skills/`: Specialized problem-solving capabilities

**When to use each**:
- Use `AGENTS.md` for information needed across all modes
- Use `.bob/rules-*/` for mode-specific deep dives
- Use `.bob/skills/` for complex multi-step procedures

## Contributing

### Adding New Rules
1. Create a branch: `git checkout -b docs/add-bob-rule`
2. Add your rule to the appropriate file
3. Test with IBM Bob
4. Submit pull request with:
   - Description of the rule
   - Why it's needed
   - Example of Bob using it

### Improving Existing Rules
1. Identify unclear or outdated rule
2. Update with clearer language or current practices
3. Test that Bob still understands it
4. Submit pull request

## Resources

- [IBM Bob Documentation](https://www.ibm.com/products/ibm-bob)
- [AgentBridge Project README](../README.md)
- [AGENTS.md](../AGENTS.md)
- [Initialization Guide](../INITIALIZATION_GUIDE.md)

## Questions?

If you have questions about the rules or skills:
1. Check the relevant `.bob/rules-*/` file
2. Ask IBM Bob in Ask mode
3. Review the troubleshooting skill
4. Create an issue in the repository

---

**Last Updated**: 2026-05-02
**Maintainer**: AgentBridge Team
**Version**: 1.0.0