package colesico.framework.security.codegen;

import colesico.framework.assist.codegen.model.ClassElement;

public class SecurityAuditorElement {

    private final ClassElement auditorClass;
    private final String[] params;

    public SecurityAuditorElement(ClassElement auditorClass, String[] params) {
        this.auditorClass = auditorClass;
        this.params = params == null ? new String[0] : params;
    }

    public ClassElement auditorClass() {
        return auditorClass;
    }

    public String[] params() {
        return params;
    }
}
