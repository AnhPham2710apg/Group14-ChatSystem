package com.group14.server.services.llm;
@FunctionalInterface public interface LlmProvider { String generate(String prompt) throws Exception; }
