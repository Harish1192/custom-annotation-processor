package org.example;

import java.util.Set;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.annotation.processing.SupportedSourceVersion;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.Diagnostic.Kind;

import com.sun.tools.javac.api.JavacTrees;
import com.sun.tools.javac.code.Flags;
import com.sun.tools.javac.code.TypeTag;
import com.sun.tools.javac.processing.JavacProcessingEnvironment;
import com.sun.tools.javac.tree.JCTree;
import com.sun.tools.javac.tree.TreeMaker;
import com.sun.tools.javac.tree.JCTree.JCVariableDecl;
import com.sun.tools.javac.util.List;
import com.sun.tools.javac.util.Names;
import com.google.auto.service.AutoService;

@SupportedAnnotationTypes({"org.example.Additional","org.example.GetterForAll"})
@SupportedSourceVersion(SourceVersion.RELEASE_21)
@AutoService(Processor.class)
public class ASTAnnotationProcessor extends AbstractProcessor {
    
    
    private JavacTrees trees; // It will find the AST node for a class,method or a field
    private TreeMaker treeMaker; //Create new AST nodes/branches
    private Names names; //Internal table that stores instances for identifiers,keywords etc

 
    @Override
    public synchronized void init(ProcessingEnvironment processingEnv){
        processingEnv.getMessager().printMessage(Kind.NOTE, "AST init start");
        super.init(processingEnv);
        JavacProcessingEnvironment javacProcessingEnv = (JavacProcessingEnvironment) processingEnv;
        if(javacProcessingEnv==null) return;
        trees= JavacTrees.instance(processingEnv);
        treeMaker=TreeMaker.instance(javacProcessingEnv.getContext());
        names=Names.instance(javacProcessingEnv.getContext());
    }
    


    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        // TODO Auto-generated method stub
        if(treeMaker==null) return false;
        //We are going to iterate through every eleent that has this "Additional" annotation
        for(Element element: roundEnv.getElementsAnnotatedWith(Additional.class)){
            processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE,"Processing "+element.getSimpleName()+" with AST processor");
            JCTree.JCClassDecl classTree=(JCTree.JCClassDecl) trees.getTree(element);
            if(classTree==null) continue;
            JCTree.JCMethodDecl sayHello =  createSayHelloMethod();
            classTree.defs=classTree.defs.append(sayHello);
        }
        //For getName()
        // for(Element element: roundEnv.getElementsAnnotatedWith(NameGetter.class)){
        //     processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE,"Creating "+element.getSimpleName()+" getter for Name with AST processor");
        //     JCTree.JCClassDecl classTree= (JCTree.JCClassDecl) trees.getTree(element);
        //     if(classTree==null) continue;
        //     classTree.defs=classTree.defs.append(createGetNameMethod());
        // }
        for(Element element : roundEnv.getElementsAnnotatedWith(GetterForAll.class)){
            JCTree.JCClassDecl classTree= (JCTree.JCClassDecl) trees.getTree(element);
            for(JCTree member: classTree.defs){
                if(member instanceof JCTree.JCVariableDecl field){
                    classTree.defs=classTree.defs.append(createGetterForAny(field));
                }
            }
        }

       return true;
    }

    private JCTree.JCMethodDecl createGetterForAny(JCTree.JCVariableDecl field){
        String fieldName=field.name.toString();
        String getterName = "get"+Character.toUpperCase(fieldName.charAt(0))+fieldName.substring(1);
        JCTree.JCFieldAccess thisField=treeMaker.Select(
            treeMaker.Ident(names.fromString("this")),names.fromString(fieldName)    
        );
        JCTree.JCReturn returnStatement=treeMaker.Return(thisField);
        JCTree.JCBlock methodBody=treeMaker.Block(0,List.of(returnStatement));

        return treeMaker.MethodDef(
            treeMaker.Modifiers(Flags.PUBLIC),
            names.fromString(getterName),
            field.vartype,
            List.nil(),List.nil(),List.nil(),
            methodBody,null
        );

    }

    private JCTree.JCMethodDecl createGetNameMethod(){
        JCTree.JCFieldAccess thisName=treeMaker.Select(
           treeMaker.Ident(names.fromString("this")),names.fromString("name")
);
        JCTree.JCReturn returnStatement=treeMaker.Return(thisName);
        JCTree.JCBlock methodBody=treeMaker.Block(0, List.of(returnStatement));
        return treeMaker.MethodDef(treeMaker.Modifiers(Flags.PUBLIC),names.fromString("getName"),
        treeMaker.Ident(names.fromString("String")),List.nil(),List.nil(),List.nil(),methodBody,null);

    }

    private JCTree.JCMethodDecl createSayHelloMethod(){
        JCTree.JCFieldAccess printlnMethod =    treeMaker.Select(
            treeMaker.Select(treeMaker.Ident(names.fromString("System")), names.fromString("out")),
        names.fromString("println")
    );
        JCTree.JCLiteral arg= treeMaker.Literal("Hello from method injected via AST");
        JCTree.JCMethodInvocation methodInvocation = treeMaker.Apply(List.nil(), printlnMethod, List.of(arg));
        JCTree.JCBlock methodBody = treeMaker.Block(0, List.of(treeMaker.Exec(methodInvocation)));
        return treeMaker.MethodDef(treeMaker.Modifiers(Flags.PUBLIC), names.fromString("sayHelloFromAST"),
    treeMaker.TypeIdent(TypeTag.VOID),List.nil(),List.nil(),List.nil(),methodBody,null);
    }
}