package org.example;

public class AppApplication {
    public static void main(String[] args){
        Worker worker=new Worker("ABC", 20);
        worker.sayHelloFromAST();
        System.out.println(worker.getName());
        System.out.println(worker.getAge());
    }
}
