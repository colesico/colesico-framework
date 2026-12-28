/*
 * Copyright © 2014-2025 Vladlen V. Larionov and others as noted.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package colesico.framework.security.codegen;


import colesico.framework.assist.StringUtils;
import colesico.framework.assist.codegen.ArrayCodegen;
import colesico.framework.assist.codegen.CodegenUtils;
import colesico.framework.assist.codegen.model.AnnotationAssist;
import colesico.framework.assist.codegen.model.ClassElement;
import colesico.framework.assist.codegen.model.ParserElement;
import colesico.framework.security.authentication.Authentication;
import colesico.framework.security.authentication.AuthenticationInterceptor;
import colesico.framework.security.authentication.AuthenticationOptions;
import colesico.framework.security.authentication.Authentications;
import colesico.framework.security.authorization.RequireIdentity;
import colesico.framework.security.authorization.RequireIdentityAudit;
import colesico.framework.security.authorization.RequireRoles;
import colesico.framework.security.authorization.RequireRolesAudit;
import colesico.framework.security.authorization.SecurityAudit;
import colesico.framework.security.authorization.SecurityAudits;
import colesico.framework.service.interception.Interceptor;
import colesico.framework.service.codegen.model.InterceptionElement;
import colesico.framework.service.codegen.model.InterceptionPhases;
import colesico.framework.service.codegen.model.ServiceFieldElement;
import colesico.framework.service.codegen.model.ServiceMethodElement;
import colesico.framework.service.codegen.modulator.Modulator;
import com.palantir.javapoet.ClassName;
import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.FieldSpec;
import com.palantir.javapoet.TypeName;

import javax.lang.model.element.Modifier;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import java.util.*;

/**
 * Generates security audit interceptors
 */
public class SecurityModulator extends Modulator {

    @Override
    public void onServiceMethodParsed(ServiceMethodElement serviceMethod) {
        super.onServiceMethodParsed(serviceMethod);

        if (serviceMethod.isPlain()) {
            return;
        }

        processAuditors();
        processAuthentications();
    }

    private void processAuditors() {
        List<SecurityAuditorElement> auditors = new ArrayList<>();

        retrieveRequireIdentity().ifPresent(auditors::add);
        retrieveRequireRoles().ifPresent(auditors::add);
        auditors.addAll(retrieveSecurityAudit());

        int auditorIdx = 0;
        for (SecurityAuditorElement sae : auditors) {
            auditorIdx++;

            // Add auditor field
            String fieldName = StringUtils.firstCharToLowerCase(sae.auditorClass().simpleName()) + auditorIdx;
            FieldSpec fieldSpec = FieldSpec.builder(TypeName.get(sae.auditorClass().originType()), fieldName).addModifiers(Modifier.PRIVATE, Modifier.FINAL).build();
            ServiceFieldElement fieldElement = new ServiceFieldElement(fieldSpec).inject();
            service.addCustomField(fieldElement);

            // Add interceptor invocation code
            CodeBlock.Builder codeBlock = CodeBlock.builder();
            codeBlock.add("$N::$N", fieldName, Interceptor.INTERCEPT_METHOD);

            ArrayCodegen paramsCodegen = new ArrayCodegen(ClassName.get(String.class));
            for (String param : sae.params()) {
                paramsCodegen.add("$S", param);
            }
            CodeBlock.Builder optionsBlock = CodeBlock.builder();
            optionsBlock.add(paramsCodegen.toFormat(), paramsCodegen.toValues());

            serviceMethod.addInterception(InterceptionPhases.AUTHORIZATION,
                    new InterceptionElement(codeBlock.build(), optionsBlock.build()));
        }
    }

    private Optional<SecurityAuditorElement> retrieveRequireIdentity() {
        var requireIdentity = serviceMethod.originMethod().annotation(RequireIdentity.class);
        if (requireIdentity == null) {
            requireIdentity = service.originClass().annotation(RequireIdentity.class);
        }
        if (requireIdentity == null) {
            return Optional.empty();
        }
        var se = new SecurityAuditorElement(ClassElement.of(processorContext().processingEnv(), RequireIdentityAudit.class), new String[0]);
        return Optional.of(se);
    }

    private Optional<SecurityAuditorElement> retrieveRequireRoles() {
        var requireRoles = serviceMethod.originMethod().annotation(RequireRoles.class);
        if (requireRoles == null) {
            requireRoles = service.originClass().annotation(RequireRoles.class);
        }
        if (requireRoles == null) {
            return Optional.empty();
        }
        var se = new SecurityAuditorElement(
                ClassElement.of(processorContext().processingEnv(), RequireRolesAudit.class),
                requireRoles.unwrap().value());
        return Optional.of(se);
    }

    private List<SecurityAuditorElement> retrieveSecurityAudit() {
        List<AnnotationAssist<SecurityAudit>> audits = findSecurityAudits(serviceMethod.originMethod());
        if (audits.isEmpty()) {
            audits = findSecurityAudits(service.originClass());
        }

        List<SecurityAuditorElement> result = new ArrayList<>();
        for (AnnotationAssist<SecurityAudit> audit : audits) {
            TypeMirror tm = audit.valueTypeMirror(SecurityAudit::value);
            SecurityAuditorElement se = new SecurityAuditorElement(
                    ClassElement.of(processorContext().processingEnv(), (DeclaredType) tm),
                    audit.unwrap().params());
            result.add(se);
        }

        return result;
    }

    private List<AnnotationAssist<SecurityAudit>> findSecurityAudits(ParserElement element) {
        List<AnnotationAssist<SecurityAudit>> result = new ArrayList<>();

        AnnotationAssist<SecurityAudit> audit = element.annotation(SecurityAudit.class);
        if (audit != null) {
            result.add(audit);
            return result;
        }

        AnnotationAssist<SecurityAudits> audits = element.annotation(SecurityAudits.class);
        if (audits != null) {
            for (SecurityAudit value : audits.unwrap().value()) {
                result.add(new AnnotationAssist<>(processorContext.processingEnv(), value));
            }
        }

        return result;
    }

    protected Set<AnnotationAssist<Authentication>> findMethodAuthentications() {
        final Set<AnnotationAssist<Authentication>> result = new HashSet<>();

        AnnotationAssist<Authentication> auth = serviceMethod.originMethod().annotation(Authentication.class);
        if (auth != null) {
            result.add(auth);
        } else {
            AnnotationAssist<Authentications> auths = serviceMethod.originMethod().annotation(Authentications.class);
            if (auths != null) {
                for (Authentication au : auths.unwrap().value()) {
                    auth = new AnnotationAssist<>(processorContext.processingEnv(), au);
                    result.add(auth);
                }
            }
        }
        return result;
    }

    protected Set<AnnotationAssist<Authentication>> findClassAuthentications() {
        final Set<AnnotationAssist<Authentication>> result = new HashSet<>();

        AnnotationAssist<Authentication> auth = service.originClass().annotation(Authentication.class);
        if (auth != null) {
            result.add(auth);
        } else {
            AnnotationAssist<Authentications> auths = service.originClass().annotation(Authentications.class);
            if (auths != null) {
                for (Authentication au : auths.unwrap().value()) {
                    auth = new AnnotationAssist<>(processorContext.processingEnv(), au);
                    result.add(auth);
                }
            }
        }
        return result;
    }

    private void processAuthentications() {

        Set<AnnotationAssist<Authentication>> authentications = findMethodAuthentications();
        if (authentications.isEmpty()) {
            authentications = findClassAuthentications();
        }

        if (authentications.isEmpty()) {
            return;
        }

        AnnotationAssist<AuthenticationOptions> authenticationOptions = serviceMethod.originMethod().annotation(AuthenticationOptions.class);
        if (authenticationOptions == null) {
            authenticationOptions = service.originClass().annotation(AuthenticationOptions.class);
        }

        CodeBlock.Builder resHandelrCb = CodeBlock.builder();

        var strategy = AuthenticationOptions.Strategy.IF_NECESSARY.name();
        if (authenticationOptions != null) {
            strategy = authenticationOptions.unwrap().strategy().name();
            TypeMirror handlerClass = authenticationOptions.valueTypeMirror(AuthenticationOptions::resultHandler);
            if (CodegenUtils.isAssignable(Class.class, handlerClass, processorContext.processingEnv())) {
                resHandelrCb.add("null");
            } else {
                resHandelrCb.add("$T.class", TypeName.get(handlerClass));
            }
        } else {
            resHandelrCb.add("null");
        }

        // Add authentication interceptor field
        String fieldName = StringUtils.firstCharToLowerCase(AuthenticationInterceptor.class.getSimpleName());
        FieldSpec fieldSpec = FieldSpec.builder(ClassName.get(AuthenticationInterceptor.class), fieldName).addModifiers(Modifier.PRIVATE, Modifier.FINAL).build();
        ServiceFieldElement fieldElement = new ServiceFieldElement(fieldSpec).inject();
        service.addCustomField(fieldElement);

        // Sources classes code
        CodeBlock.Builder paramsCode = CodeBlock.builder();
        paramsCode.add("new $T(", ClassName.get(AuthenticationInterceptor.Options.class));
        ArrayCodegen paramsCodegen = new ArrayCodegen(ClassName.get(AuthenticationInterceptor.AuthenticatorSpec.class));
        for (var authentication : authentications) {
            TypeMirror authenticatorClass = authentication.valueTypeMirror(Authentication::value);
            TypeMirror classifier = authentication.valueTypeMirror(Authentication::classed);
            CodeBlock.Builder classedCb = CodeBlock.builder();
            if (CodegenUtils.isAssignable(Class.class, classifier, processorContext.processingEnv())) {
                classedCb.add("null");
            } else {
                classedCb.add("$T.class", TypeName.get(classifier));
            }

            paramsCodegen.add("\n $T.$N($T.class, $L)",
                    ClassName.get(AuthenticationInterceptor.AuthenticatorSpec.class),
                    AuthenticationInterceptor.AuthenticatorSpec.OF_METHOD,
                    TypeName.get(authenticatorClass),
                    classedCb.build()
            );
        }
        paramsCode.add(paramsCodegen.toFormat(), paramsCodegen.toValues());


        paramsCode.add(",\n $T.$L,\n $L)",
                ClassName.get(AuthenticationOptions.Strategy.class),
                strategy,
                resHandelrCb.build()
        );

        // Add interceptor invocation code
        CodeBlock.Builder interceptorCode = CodeBlock.builder();
        interceptorCode.add("$N::$N", fieldName, Interceptor.INTERCEPT_METHOD);
        serviceMethod.addInterception(InterceptionPhases.AUTHENTICATION,
                new InterceptionElement(interceptorCode.build(), paramsCode.build()));
    }

}
