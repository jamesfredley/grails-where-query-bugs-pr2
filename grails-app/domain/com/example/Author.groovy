package com.example

class Author {
    String name
    static hasMany = [books: Book]
}
