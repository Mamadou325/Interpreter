import AST.*;
import java.util.*;

// part 1 for interpreter

public class Interpreter {
    private HashMap<String, String[]> definitions;
    private HashMap<String, VariableInstance[]> variables;
    private HashMap<String, StructInstance[]> structures;

    public void Interpret(Nusha tree) throws Exception {
        definitions = new HashMap<>();
        variables = new HashMap<>();
        structures = new HashMap<>();

        // getting the defintions from the AST
        for (int i = 0; i < tree.definitions.definition.size(); i++) {
            Definition def = tree.definitions.definition.get(i);

            if (def.choices.isPresent()) { // only handle choices for now
                List<String> choices = def.choices.get().choice;

                String[] choiceArray = new String[choices.size()];
                for (int j = 0; j < choices.size(); j++) {
                    choiceArray[j] = choices.get(j);
                }
                definitions.put(def.definitionName, choiceArray);
            }
        }

        // adding variables and structures
        for (int i = 0; i < tree.variables.variable.size(); i++) {
            Variable var = tree.variables.variable.get(i);
            if (definitions.containsKey(var.type)) {
                createVariable(var);
            } else {
                createStruct(var, tree);
            }
        }

        processUnique();
        printAssignments();
    }

    private void createVariable(Variable var) {
        int size;
        String name;

        String[] options = definitions.get(var.type);   // just need options for this variable type
        if (var.size.isPresent()) {
            size = Integer.parseInt(var.size.get());
        } else {
            size = 1;
        }

        VariableInstance[] instances = new VariableInstance[size];
        for (int i = 0; i < size; i++) {
            if (size > 1) {  // build name with index only if it's an array
                name = var.variableName + "[" + i + "]";
            } else {
                name = var.variableName;
            }
            instances[i] = new VariableInstance(name, var.type, options, false);
            instances[i].currentValue = 0;
        }
        variables.put(var.variableName, instances);
    }

    private void createStruct(Variable var, Nusha tree) throws Exception {
        int size;
        String name;

        NStruct structDef = null;

        for (int i = 0; i < tree.definitions.definition.size(); i++) {   // look for struct defintion in AST
            Definition def = tree.definitions.definition.get(i);
            if (def.definitionName.equals(var.type) && def.nstruct.isPresent()) {
                structDef = def.nstruct.get();
                break;
            }
        }
        if (structDef == null) {
            throw new Exception("Struct not found: " + var.type);
        }

        if (var.size.isPresent()) {
            size = Integer.parseInt(var.size.get());
        } else {
            size = 1;
        }

        StructInstance[] structs = new StructInstance[size];

        for (int i = 0; i < size; i++) {
            if (size > 1) {
                name = var.variableName + "[" + i + "]";
            } else {
                name = var.variableName;
            }
            StructInstance struct = new StructInstance(name, var.type);

            for (int j = 0; j < structDef.entry.size(); j++) {  // add all members
                Entry entry = structDef.entry.get(j);

                String[] defChoices = definitions.get(entry.type);

                String memberName = name + "." + entry.name;

                VariableInstance member = new VariableInstance(memberName, entry.type, defChoices, entry.unique);
                member.currentValue = 0;
                struct.members.put(entry.name, member);
            }

            structs[i] = struct;
        }

        structures.put(var.variableName, structs);
    }

    private void processUnique() {

        String[] structNames = structures.keySet().toArray(new String[0]);

        for (int i = 0; i < structNames.length; i++) {
            // going through all struct arrays
            StructInstance[] structArray = structures.get(structNames[i]);

            if (structArray.length < 2) {
                continue;  // only skips if not enough to be unique
            }

            int uniqueCount = 0;

            for (int j = 0; j < structArray.length; j++) {
                StructInstance struct = structArray[j];
                VariableInstance[] members = struct.members.values().toArray(new VariableInstance[0]);

                for (int k = 0; k < members.length; k++) {
                    if (members[k].isUnique) {
                        uniqueCount++;
                    }
                }
            }

            VariableInstance[] allUnique = new VariableInstance[uniqueCount];
            int index = 0;

            for (int j = 0; j < structArray.length; j++) {
                StructInstance struct = structArray[j];
                VariableInstance[] members = struct.members.values().toArray(new VariableInstance[0]);

                for (int k = 0; k < members.length; k++) {
                    if (members[k].isUnique) {
                        allUnique[index] = members[k];
                        index++;
                    }
                }
            }

            // finally link each to all others
            for (int j = 0; j < allUnique.length; j++) {
                VariableInstance current = allUnique[j];
                current.uniqueWith = new VariableInstance[allUnique.length - 1];
                int linkIndex = 0;

                for (int k = 0; k < allUnique.length; k++) {
                    if (j != k) {
                        current.uniqueWith[linkIndex] = allUnique[k];
                        linkIndex++;
                    }
                }
            }
        }
    }


    private void printAssignments() {
        // printing the basic variables
        String[] varNames = variables.keySet().toArray(new String[0]);

        for (int i = 0; i < varNames.length; i++) {
            String varName = varNames[i];
            VariableInstance[] varList = variables.get(varName);

            for (int j = 0; j < varList.length; j++) {
                VariableInstance var = varList[j];
                System.out.println(var.name + " = " + var.options[var.currentValue]);
            }
        }

        String[] structNames = structures.keySet().toArray(new String[0]);

        for (int i = 0; i < structNames.length; i++) {
            String structName = structNames[i];
            StructInstance[] structList = structures.get(structName);

            for (int j = 0; j < structList.length; j++) {
                StructInstance struct = structList[j];
                VariableInstance[] members = struct.members.values().toArray(new VariableInstance[0]);

                for (int k = 0; k < members.length; k++) {
                    VariableInstance member = members[k];
                    System.out.println(member.name + " = " + member.options[member.currentValue]);
                }
            }
        }
    }

    private class VariableInstance {
        String name;
        String type;
        String[] options;
        int currentValue;
        boolean isUnique;
        VariableInstance[] uniqueWith;

        VariableInstance(String name, String type, String[] options, boolean isUnique) {
            this.name = name;
            this.type = type;
            this.options = options;
            this.currentValue = 0;
            this.isUnique = isUnique;
            this.uniqueWith = new VariableInstance[0];  // will be better to start off empty
        }
    }

    private class StructInstance {
        String name;
        String type;
        HashMap<String, VariableInstance> members;

        StructInstance(String name, String type) {
            this.name = name;
            this.type = type;
            this.members = new HashMap<>();
        }
    }
}

