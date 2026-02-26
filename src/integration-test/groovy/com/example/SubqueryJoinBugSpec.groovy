package com.example

import grails.testing.mixin.integration.Integration
import grails.gorm.transactions.Rollback
import spock.lang.Specification
import spock.lang.Issue

@Integration
@Rollback
class SubqueryJoinBugSpec extends Specification {

    SubqueryJoinBugService subqueryJoinBugService

    def setup() {
        Book.withTransaction {
            Book.list()*.delete(flush: true)
            Author.list()*.delete(flush: true)
        }

        Author.withTransaction {
            def authorA = new Author(name: 'Author A').save(flush: true, failOnError: true)
            def authorB = new Author(name: 'Author B').save(flush: true, failOnError: true)
            def authorC = new Author(name: 'Author C').save(flush: true, failOnError: true)
            new Book(title: 'Novel', author: authorA).save(flush: true, failOnError: true)
            new Book(title: 'Biography of X', author: authorC).save(flush: true, failOnError: true)
        }
    }

    @Issue("https://github.com/apache/grails-core/issues/14485")
    def "BUG #14485 - LEFT JOIN in subquery is downgraded to INNER JOIN"() {
        when: "querying authors via subquery with LEFT JOIN on books"
        def results = subqueryJoinBugService.findAuthorsWithNullOrBiographyBooks()

        then: """
            BUG: The LEFT JOIN in the subquery is downgraded to INNER JOIN,
            so Author B (with no books) is excluded even though
            isNull('title') should match via LEFT JOIN.
            Only Author C (with biography) is returned instead of B and C.
        """
        results.size() == 1
        results[0].name == 'Author C'

        // CORRECT behavior after fix:
        // results.size() == 2
        // results*.name.sort() == ['Author B', 'Author C']
    }

    @Issue("https://github.com/apache/grails-core/issues/14485")
    def "direct LEFT JOIN where query correctly returns authors without books"() {
        when: "querying directly (not as subquery) with LEFT JOIN"
        def results = subqueryJoinBugService.findAuthorsDirectLeftJoin()

        then: "LEFT JOIN works correctly for direct queries - Author B is found"
        results.size() == 1
        results[0].name == 'Author B'
    }
}
