package com.hamza.gymapp.data.api;

import java.util.List;

/** wger'in sayfalı cevabı: toplam sayı, sonraki sayfanın adresi ve bu sayfanın kayıtları. */
public class WgerPage<T> {

    public int count;

    /** Son sayfada null */
    public String next;

    public List<T> results;
}
