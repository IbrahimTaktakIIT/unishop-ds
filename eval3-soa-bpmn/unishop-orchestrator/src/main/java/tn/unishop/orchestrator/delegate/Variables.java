package tn.unishop.orchestrator.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;

/** Les nombres arrivent en Integer (JSON) ou en Long (formulaire Tasklist). */
final class Variables {
    private Variables() { }

    static long entier(DelegateExecution execution, String nom) {
        return ((Number) execution.getVariable(nom)).longValue();
    }
}
