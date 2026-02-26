package com.example

import grails.gorm.transactions.Transactional
import jakarta.persistence.criteria.JoinType

@Transactional(readOnly = true)
class SubqueryJoinBugService {

    List<Author> findAuthorsWithNullOrBiographyBooks() {
        def subquery = Author.where {
            join('books', JoinType.LEFT)
            books {
                or {
                    isNull('title')
                    ilike('title', '%biography%')
                }
            }
        }.id()

        Author.where {
            'in'('id', subquery)
        }.list()
    }

    List<Author> findAuthorsDirectLeftJoin() {
        Author.where {
            join('books', JoinType.LEFT)
            books {
                isNull('title')
            }
        }.list()
    }
}
