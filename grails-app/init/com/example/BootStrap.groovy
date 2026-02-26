package com.example

class BootStrap {

    def init = {
        Author.withTransaction {
            def authorA = new Author(name: 'Author A').save(flush: true, failOnError: true)
            def authorB = new Author(name: 'Author B').save(flush: true, failOnError: true)
            def authorC = new Author(name: 'Author C').save(flush: true, failOnError: true)
            new Book(title: 'Novel', author: authorA).save(flush: true, failOnError: true)
            new Book(title: 'Biography of X', author: authorC).save(flush: true, failOnError: true)
        }
    }


    def destroy = {
    }

}