package betterquesting.compat.mc;

import java.util.ArrayList;
import java.util.Objects;

public class NonNullList<E> extends ArrayList<E>
{
    public static <E> NonNullList<E> create()
    {
        return new NonNullList<>();
    }

    @Override
    public boolean add(E element)
    {
        return super.add(Objects.requireNonNull(element));
    }
}
