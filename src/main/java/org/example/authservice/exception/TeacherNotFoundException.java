package org.example.authservice.exception;

public class TeacherNotFoundException extends RuntimeException{
    public TeacherNotFoundException(String message) { super(message); }
}
