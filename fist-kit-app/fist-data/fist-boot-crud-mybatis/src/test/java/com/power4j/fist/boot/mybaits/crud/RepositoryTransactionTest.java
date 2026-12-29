package com.power4j.fist.boot.mybaits.crud;

import com.power4j.fist.boot.mybaits.crud.repository.Book;
import com.power4j.fist.boot.mybaits.crud.repository.BookRepository;
import com.power4j.fist.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@AutoConfigureTestDatabase
class RepositoryTransactionTest {

	@Autowired
	private BookRepository books;

	@MockitoSpyBean
	private DataSource dataSource;

	@MockitoSpyBean
	private PlatformTransactionManager transactions;

	@Test
	void buildingWrappersDoesNotBorrowConnections() throws SQLException {
		clearInvocations(dataSource, transactions);
		books.lambdaWrapper();
		books.querying();
		books.updating();
		verify(dataSource, never()).getConnection();
		verify(transactions, never()).getTransaction(any());
	}

	@Test
	void readsDoNotStartTransactions() {
		Book book = books.saveOne(Book.of(101L));
		try {
			verify(transactions).commit(any());
			clearInvocations(transactions);
			assertTrue(books.findOneById(book.getId()).isPresent());
			assertTrue(books.existsById(book.getId()));
			var filter = books.lambdaWrapper().eq(Book::getId, book.getId());
			assertEquals(1, books.countBy(filter));
			var page = books.findAllBy(PageRequest.of(1, 10), filter);
			assertEquals(1, page.getTotalElements());
			assertEquals(List.of(book), page.getContent());
			verify(transactions, never()).getTransaction(any());
		}
		finally {
			books.deleteOneById(book.getId());
		}
	}

	@Test
	void readsAndWritesParticipateInOuterTransaction() {
		new TransactionTemplate(transactions).executeWithoutResult(status -> {
			books.saveOne(Book.of(102L));
			assertTrue(books.existsById(102L));
			status.setRollbackOnly();
		});
		assertFalse(books.existsById(102L));
	}

	@Test
	void failedBatchRollsBackFlushedInserts() {
		// 每条记录单独刷入数据库，第二条主键冲突时第一条也必须回滚。
		assertThrows(DataIntegrityViolationException.class,
				() -> books.saveAll(List.of(Book.of(103L), Book.of(103L)), 1));
		assertFalse(books.existsById(103L));
	}

	@Test
	void failedBatchRollsBackFlushedUpdates() {
		Book first = Book.of(104L);
		books.saveAll(List.of(first, Book.of(105L)));
		try {
			List<Book> changes = List.of(new Book(104L, "changed"), new Book(105L, "x".repeat(256)));
			assertThrows(DataIntegrityViolationException.class, () -> books.updateAllById(changes, 1));
			assertEquals(first, books.findOneById(104L).orElseThrow());
		}
		finally {
			books.deleteAllById(List.of(104L, 105L));
		}
	}

}
