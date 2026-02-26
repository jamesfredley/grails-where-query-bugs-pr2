package com.example

class Book {
    String title
    static belongsTo = [author: Author]
}
