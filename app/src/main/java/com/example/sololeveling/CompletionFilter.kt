package com.example.sololeveling

internal enum class CompletionFilter {
    ALL, PENDING, DONE;

    fun matches(completed:Boolean)=when(this){
        ALL->true
        PENDING->!completed
        DONE->completed
    }

    // The original position identifies the illustration even in a filtered grid.
    fun achievements(entries:List<Triple<String,String,Boolean>>)=
        entries.withIndex().filter { matches(it.value.third) }
}
