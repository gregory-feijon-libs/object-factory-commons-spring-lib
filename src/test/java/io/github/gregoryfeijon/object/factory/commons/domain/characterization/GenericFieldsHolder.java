package io.github.gregoryfeijon.object.factory.commons.domain.characterization;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Fields with the generic shapes that object-factory-util resolves through {@code ReflectionTypeUtil.getRawType}.
 *
 * @param <T> bounded type variable
 * @param <U> unbounded type variable
 */
@SuppressWarnings("unused")
public class GenericFieldsHolder<T extends Number, U> {

    private String plain;
    private int primitive;
    private String[] plainArray;
    private List<String> list;
    private Map<String, List<Integer>> nestedMap;
    private Set<? extends Number> upperWildcardSet;
    private List<? super Integer> lowerWildcardList;
    private List<?> unboundedWildcardList;
    private T bounded;
    private U unbounded;
    private T[] boundedArray;
    private List<String>[] parameterizedArray;
}
