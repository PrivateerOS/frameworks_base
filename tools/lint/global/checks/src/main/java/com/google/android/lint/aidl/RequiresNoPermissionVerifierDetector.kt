/*
 * Copyright (C) 2024 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.android.lint.aidl

import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.Context
import com.android.tools.lint.detector.api.JavaContext
import org.jetbrains.uast.UBlockExpression
import com.android.tools.lint.detector.api.interprocedural.CallGraphResult
import com.android.tools.lint.detector.api.interprocedural.ContextualNode
import com.android.tools.lint.detector.api.interprocedural.buildContextualCallGraph
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import org.jetbrains.uast.UMethod
import com.android.tools.lint.detector.api.interprocedural.ContextualCallGraph

/**
 * Ensures that AIDL implementations annotated with @RequiresNoPermission don't perform any
 * permission checks.
 */
class RequiresNoPermissionVerifierDetector : AidlImplementationDetector() {
    override fun isCallGraphRequired(): Boolean = true

    override fun visitAidlMethod(
        context: JavaContext,
        node: UMethod,
        interfaceName: String,
        body: UBlockExpression,
    ) {
        if (context.evaluator.isAbstract(node)) return

        if (!node.hasAnnotation(ANNOTATION_REQUIRES_NO_PERMISSION)) return

        sources.add(node)
    }

    override fun analyzeCallGraph(context: Context, callGraph: CallGraphResult) {
        val contextualGraph = callGraph.callGraph
            .buildContextualCallGraph(callGraph.receiverEval)

        val entryPoints = contextualGraph.contextualNodes.filter {
            val element = (it.node.target.element as? UMethod) ?: false
            sources.contains(element)
        }

        val wrongRequiresNoPermissionLocations =
            entryPoints.filter { callsPermissionMethod(contextualGraph, it) }
                .map { it.node.target.element as? UMethod }
                .mapNotNull {
                    it?.uAnnotations
                        ?.filter { it.qualifiedName == ANNOTATION_REQUIRES_NO_PERMISSION }
                        ?.first()
                }
                .map {
                    context.getLocation(it)
                }

        for (location in wrongRequiresNoPermissionLocations) {
            context.report(
                ISSUE_WRONG_REQUIRES_NO_PERMISSION,
                location,
                """
                    Method performing permission check should not be annotated with \
                    @RequiresNoPermission.
                """.trimIndent()
            )
        }
    }

    private val sources = HashSet<UMethod>()

    private fun callsPermissionMethod(graph: ContextualCallGraph, node: ContextualNode): Boolean {
        if (nodePermissionMethodMap.containsKey(node))
            return nodePermissionMethodMap.getValue(node)

        if (isPermissionMethod(node)) {
            nodePermissionMethodMap[node] = true
            return true
        }

        nodesInStack.add(node)

        val neighbors = graph.outEdges(node).map { it.contextualNode }
        for (neighbor in neighbors) {
            if (nodesInStack.contains(neighbor))
                continue

            if (callsPermissionMethod(graph, neighbor)) {
                nodesInStack.remove(node)
                nodePermissionMethodMap[node] = true
                return true
            }
        }

        nodesInStack.remove(node)
        nodePermissionMethodMap[node] = false
        return false
    }

    private val nodePermissionMethodMap = HashMap<ContextualNode, Boolean>()
    private val nodesInStack = HashSet<ContextualNode>()

    private fun isPermissionMethod(contextualNode: ContextualNode): Boolean {
        val method = (contextualNode.node.target.element as? UMethod) ?: return false
        return method.hasAnnotation(ANNOTATION_PERMISSION_METHOD)
    }

    companion object {
        private const val ANNOTATION_PERMISSION_METHOD = "android.annotation.PermissionMethod"

        private val EXPLANATION_WRONG_REQUIRES_NO_PERMISSION = """
            If an AIDL API implementation is annotated with @RequiresNoPermission, then it must not
            perform any permission checks. Instead, it should be annotated with @EnforcePermission
            or @PermissionManuallyEnforced.
        """.trimIndent()

        @JvmField
        val ISSUE_WRONG_REQUIRES_NO_PERMISSION = Issue.create(
            id = "WrongRequiresNoPermission",
            briefDescription = "@RequiresNoPermission used but permission check found",
            explanation = EXPLANATION_WRONG_REQUIRES_NO_PERMISSION,
            category = Category.CORRECTNESS,
            priority = 5,
            severity = Severity.ERROR,
            implementation = Implementation(
                RequiresNoPermissionVerifierDetector::class.java,
                Scope.JAVA_FILE_SCOPE
            )
        )
    }
}
