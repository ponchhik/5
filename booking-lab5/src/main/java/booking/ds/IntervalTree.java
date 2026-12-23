package booking.ds;

import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Function;

// Дерево интервалов: АВЛ-дерево поиска по началу интервала.
public final class IntervalTree<P extends Comparable<? super P>, V> {
    private static final int MAX_IMBALANCE = 1;

    private static final class Node<P extends Comparable<? super P>, V> {
        private V value;
        private Node<P, V> left;
        private Node<P, V> right;
        private int height = 1;
        private P maxEnd;

        private Node(V value, P end) {
            this.value = value;
            this.maxEnd = end;
        }
    }

    private final Function<? super V, ? extends P> startOf;
    private final Function<? super V, ? extends P> endOf;
    private final Comparator<? super V> tieBreaker;
    private Node<P, V> root;
    private int size;

    public IntervalTree(Function<? super V, ? extends P> startOf,
                        Function<? super V, ? extends P> endOf,
                        Comparator<? super V> tieBreaker) {
        this.startOf = startOf;
        this.endOf = endOf;
        this.tieBreaker = tieBreaker;
    }

    public int size() {
        return size;
    }

    public int height() {
        return heightOf(root);
    }

    public void clear() {
        root = null;
        size = 0;
    }

    public boolean insert(V value) {
        int before = size;
        root = insert(root, value);
        return size > before;
    }

    public boolean remove(V value) {
        int before = size;
        root = remove(root, value);
        return size < before;
    }

    // Элементы в порядке возрастания ключа
    public void forEachInOrder(Consumer<? super V> action) {
        inOrder(root, action);
    }

    // Все интервалы, пересекающиеся с [from, to), в порядке возрастания начала
    public void forEachOverlapping(P from, P to, Consumer<? super V> action) {
        visitOverlapping(root, from, to, action);
    }

    private int compare(V a, V b) {
        int byStart = startOf.apply(a).compareTo(startOf.apply(b));
        return byStart != 0 ? byStart : tieBreaker.compare(a, b);
    }

    private Node<P, V> insert(Node<P, V> node, V value) {
        if (node == null) {
            size++;
            return new Node<>(value, endOf.apply(value));
        }
        int cmp = compare(value, node.value);
        if (cmp < 0) {
            node.left = insert(node.left, value);
        } else if (cmp > 0) {
            node.right = insert(node.right, value);
        } else {
            return node;
        }
        return rebalance(node);
    }

    private Node<P, V> remove(Node<P, V> node, V value) {
        if (node == null) return null;
        int cmp = compare(value, node.value);
        if (cmp < 0) {
            node.left = remove(node.left, value);
        } else if (cmp > 0) {
            node.right = remove(node.right, value);
        } else {
            size--;
            if (node.left == null) return node.right;
            if (node.right == null) return node.left;
            Node<P, V> successor = node.right;
            while (successor.left != null) successor = successor.left;
            node.value = successor.value;
            node.right = removeMin(node.right);
        }
        return rebalance(node);
    }

    private Node<P, V> removeMin(Node<P, V> node) {
        if (node.left == null) return node.right;
        node.left = removeMin(node.left);
        return rebalance(node);
    }

    private void visitOverlapping(Node<P, V> node, P from, P to, Consumer<? super V> action) {
        if (node == null || node.maxEnd.compareTo(from) <= 0) return;
        visitOverlapping(node.left, from, to, action);
        // этот узел и всё правое поддерево начинаются не раньше to — дальше пересечений нет
        if (startOf.apply(node.value).compareTo(to) >= 0) return;
        if (endOf.apply(node.value).compareTo(from) > 0) action.accept(node.value);
        visitOverlapping(node.right, from, to, action);
    }

    private void inOrder(Node<P, V> node, Consumer<? super V> action) {
        if (node == null) return;
        inOrder(node.left, action);
        action.accept(node.value);
        inOrder(node.right, action);
    }

    private static <P extends Comparable<? super P>, V> int heightOf(Node<P, V> node) {
        return node == null ? 0 : node.height;
    }

    // Пересчёт высоты и max_end узла по его детям
    private void update(Node<P, V> node) {
        node.height = 1 + Math.max(heightOf(node.left), heightOf(node.right));
        P max = endOf.apply(node.value);
        if (node.left != null && node.left.maxEnd.compareTo(max) > 0) max = node.left.maxEnd;
        if (node.right != null && node.right.maxEnd.compareTo(max) > 0) max = node.right.maxEnd;
        node.maxEnd = max;
    }

    private Node<P, V> rebalance(Node<P, V> node) {
        update(node);
        int balance = heightOf(node.left) - heightOf(node.right);
        if (balance > MAX_IMBALANCE) {
            if (heightOf(node.left.left) < heightOf(node.left.right)) {
                node.left = rotateLeft(node.left);
            }
            return rotateRight(node);
        }
        if (balance < -MAX_IMBALANCE) {
            if (heightOf(node.right.right) < heightOf(node.right.left)) {
                node.right = rotateRight(node.right);
            }
            return rotateLeft(node);
        }
        return node;
    }

    private Node<P, V> rotateRight(Node<P, V> top) {
        Node<P, V> pivot = top.left;
        top.left = pivot.right;
        pivot.right = top;
        update(top);
        update(pivot);
        return pivot;
    }

    private Node<P, V> rotateLeft(Node<P, V> top) {
        Node<P, V> pivot = top.right;
        top.right = pivot.left;
        pivot.left = top;
        update(top);
        update(pivot);
        return pivot;
    }
}
