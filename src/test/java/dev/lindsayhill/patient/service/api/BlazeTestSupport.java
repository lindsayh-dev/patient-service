package dev.lindsayhill.patient.service.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.EscapeBuilder;
import com.blazebit.persistence.KeysetPage;
import com.blazebit.persistence.LikeBuilder;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.PaginatedCriteriaBuilder;
import com.blazebit.persistence.RestrictionBuilder;
import com.blazebit.persistence.SubqueryBuilder;
import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.WhereOrBuilder;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViewSetting;
import com.blazebit.persistence.view.Sorter;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.mockito.ArgumentCaptor;
import org.mockito.stubbing.Answer;

/** Mockito helpers for unit testing services that build Blaze-Persistence search queries. */
public final class BlazeTestSupport {

  private BlazeTestSupport() {}

  /**
   * Stubs a search: {@code builderFactory.create(entityManager, entityClass, alias)} returns a
   * {@link FluentQuery}, and the view query built from it returns {@code results} for any page.
   */
  public static FluentQuery stubSearch(
      CriteriaBuilderFactory builderFactory,
      EntityManager entityManager,
      EntityViewManager entityViewManager,
      Class<?> entityClass,
      String alias,
      PagedList<?> results) {
    FluentQuery query = new FluentQuery(entityViewManager);
    doReturn(query.criteria()).when(builderFactory).create(entityManager, entityClass, alias);
    doReturn(query.viewQuery).when(entityViewManager).applySetting(any(), any());
    doReturn(query.paginated).when(query.viewQuery).page(anyInt(), anyInt());
    doReturn(results).when(query.paginated).getResultList();
    return query;
  }

  public static <E extends Enum<E>> SortOrder<E> sort(
      E field, SortOrderDirection direction, NullHandling nullHandling) {
    return SortOrder.<E>builder()
        .field(field)
        .direction(direction)
        .nullHandling(nullHandling)
        .build();
  }

  /** Builds the expected sorters, in order, from {@code attribute, sorter} pairs. */
  public static Map<String, Sorter> sorters(Object... attributeSorterPairs) {
    Map<String, Sorter> sorters = new LinkedHashMap<>();
    for (int i = 0; i < attributeSorterPairs.length; i += 2) {
      sorters.put((String) attributeSorterPairs[i], (Sorter) attributeSorterPairs[i + 1]);
    }
    return sorters;
  }

  /**
   * One mock behind every Blaze builder interface a search chain goes through. Each builder call
   * returns the same mock, so a chain like {@code cb.where(..).like().value(..).escape(..)} runs
   * and every step can be verified through the typed accessors.
   */
  public static final class FluentQuery {

    private static final Answer<Object> RETURNS_BUILDER =
        invocation ->
            invocation.getMethod().getReturnType().isInstance(invocation.getMock())
                ? invocation.getMock()
                : RETURNS_DEFAULTS.answer(invocation);

    private final Object builder =
        mock(
            CriteriaBuilder.class,
            withSettings()
                .extraInterfaces(
                    RestrictionBuilder.class,
                    LikeBuilder.class,
                    EscapeBuilder.class,
                    WhereOrBuilder.class,
                    SubqueryInitiator.class,
                    SubqueryBuilder.class)
                .defaultAnswer(RETURNS_BUILDER));

    private final EntityViewManager entityViewManager;
    private final CriteriaBuilder<?> viewQuery = mock(CriteriaBuilder.class);
    private final PaginatedCriteriaBuilder<?> paginated = mock(PaginatedCriteriaBuilder.class);

    private FluentQuery(EntityViewManager entityViewManager) {
      this.entityViewManager = entityViewManager;
    }

    @SuppressWarnings("unchecked")
    public <T> CriteriaBuilder<T> criteria() {
      return (CriteriaBuilder<T>) builder;
    }

    @SuppressWarnings("unchecked")
    public RestrictionBuilder<Object> restriction() {
      return (RestrictionBuilder<Object>) builder;
    }

    @SuppressWarnings("unchecked")
    public LikeBuilder<Object> like() {
      return (LikeBuilder<Object>) builder;
    }

    @SuppressWarnings("unchecked")
    public EscapeBuilder<Object> escape() {
      return (EscapeBuilder<Object>) builder;
    }

    @SuppressWarnings("unchecked")
    public WhereOrBuilder<Object> whereOr() {
      return (WhereOrBuilder<Object>) builder;
    }

    @SuppressWarnings("unchecked")
    public SubqueryInitiator<Object> subqueryInitiator() {
      return (SubqueryInitiator<Object>) builder;
    }

    @SuppressWarnings("unchecked")
    public SubqueryBuilder<Object> subquery() {
      return (SubqueryBuilder<Object>) builder;
    }

    /** The view query the entity view setting was applied to, for verifying the page. */
    public CriteriaBuilder<?> viewQuery() {
      return viewQuery;
    }

    /** The entity view setting applied to this query. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public EntityViewSetting<?, ?> setting() {
      ArgumentCaptor<EntityViewSetting> captor = ArgumentCaptor.forClass(EntityViewSetting.class);
      verify(entityViewManager).applySetting(captor.capture(), same(criteria()));
      return captor.getValue();
    }

    /** Asserts the setting's attribute sorters, in order. */
    public void assertSorters(Map<String, Sorter> expected) {
      Map<String, Sorter> actual = setting().getAttributeSorters();
      assertThat(actual.keySet()).containsExactlyElementsOf(expected.keySet());
      assertThat(actual).usingRecursiveComparison().isEqualTo(expected);
    }
  }

  /** A real list for {@code getResultList()}, since PagedResponse copies it. */
  public static final class TestPagedList<T> extends ArrayList<T> implements PagedList<T> {

    private final int page;
    private final int maxResults;
    private final long totalSize;
    private final int totalPages;

    public TestPagedList(List<T> content, int page, int maxResults, long totalSize) {
      super(content);
      this.page = page;
      this.maxResults = maxResults;
      this.totalSize = totalSize;
      this.totalPages = (int) ((totalSize + maxResults - 1) / maxResults);
    }

    @Override
    public int getSize() {
      return size();
    }

    @Override
    public long getTotalSize() {
      return totalSize;
    }

    @Override
    public int getPage() {
      return page;
    }

    @Override
    public int getTotalPages() {
      return totalPages;
    }

    @Override
    public int getFirstResult() {
      return (page - 1) * maxResults;
    }

    @Override
    public int getMaxResults() {
      return maxResults;
    }

    @Override
    public KeysetPage getKeysetPage() {
      return null;
    }
  }
}
