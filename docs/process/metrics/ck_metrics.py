"""
Chidamber & Kemerer (CK) metrics and cyclomatic complexity for every class in
a Java source folder (Lab 11). Writes one CSV row per class.

    pip install javalang
    python docs/process/metrics/ck_metrics.py src docs/process/metrics/ck-now.csv

(The output file is the second argument rather than "> file", because
Windows PowerShell 5 would write "> file" as UTF-16.)

How each number is counted (the Lab 11 definitions):
  CC    per method: decisions + 1. A decision is if, for, for-each, while,
        do-while, each case label (not default), catch, ?: and each && or ||.
        This matches lizard, which we use for the per-method CC table.
  WMC   sum of CC over the class's methods and constructors that have a body.
  DIT   depth of inheritance: 1 for a class that extends only Object, +1 per
        superclass. A superclass outside our code (JFrame, Thread...) counts as
        one more level. Interfaces and enums are 1.
  NOC   classes in our code that extend this one directly.
  CBO   other classes of ours that this class uses (fields, parameters,
        variables, new, static calls). Java library classes don't count.
  RFC   methods of the class + distinct methods it calls.
  LCOM  CK's original version: pairs of instance methods that share no field,
        minus pairs that share at least one, never below 0. High = the class
        does several unrelated jobs.
Nested classes are measured on their own, named Outer.Inner. Anonymous classes
and lambdas count toward the method that contains them.
"""
import csv
import glob
import os
import sys
from itertools import combinations

import javalang
from javalang import tree as T

TYPES = (T.ClassDeclaration, T.EnumDeclaration, T.InterfaceDeclaration)
DECISIONS = (T.IfStatement, T.ForStatement, T.WhileStatement, T.DoStatement,
             T.CatchClause, T.TernaryExpression)


def members(decl):
    """Fields, methods and nested types of a class, enum or interface."""
    body = decl.body
    if body is None:
        return []
    if isinstance(body, list):
        return body
    return list(getattr(body, "declarations", None) or [])  # enums keep them here


def walk(node, skip_types=True):
    """Every node under node, not entering nested type declarations."""
    stack = [node]
    while stack:
        n = stack.pop()
        if isinstance(n, T.Node):
            yield n
            for child in n.children:
                if skip_types and isinstance(child, TYPES):
                    continue
                stack.append(child)
        elif isinstance(n, (list, tuple, set)):
            stack.extend(n)


def complexity(method):
    cc = 1
    for n in walk(method):
        if isinstance(n, DECISIONS):
            cc += 1
        elif isinstance(n, T.SwitchStatementCase):
            cc += len(n.case)  # "default:" has no labels
        elif isinstance(n, T.BinaryOperation) and n.operator in ("&&", "||"):
            cc += 1
    return cc


def type_names(node):
    """Simple names of every type this node mentions."""
    names = set()
    for n in walk(node):
        if isinstance(n, T.ReferenceType):
            t = n
            while t is not None:
                names.update(t.name.split("."))
                t = t.sub_type
        elif isinstance(n, (T.MethodInvocation, T.MemberReference)) and n.qualifier:
            names.update(str(n.qualifier).split("."))
    return names


def fields_used(method, fields):
    used = set()
    for n in walk(method):
        if isinstance(n, T.MemberReference) and n.member in fields and n.qualifier in ("", None, "this"):
            used.add(n.member)
        elif isinstance(n, T.This):
            for s in n.selectors or []:
                if isinstance(s, T.MemberReference) and s.member in fields:
                    used.add(s.member)
    return used


def collect(src_root):
    classes = []
    for path in sorted(glob.glob(os.path.join(src_root, "**", "*.java"), recursive=True)):
        with open(path, encoding="utf-8") as f:
            unit = javalang.parse.parse(f.read())
        package = unit.package.name if unit.package else ""

        def visit(decl, outer):
            name = f"{outer}.{decl.name}" if outer else decl.name
            classes.append((package, name, os.path.relpath(path, src_root), decl))
            for member in members(decl):
                if isinstance(member, TYPES):
                    visit(member, name)

        for decl in unit.types:
            visit(decl, "")
    return classes


def measure(src_root):
    classes = collect(src_root)
    ours = {}
    for package, name, _, decl in classes:
        ours.setdefault(decl.name, []).append(name)
    parent = {}
    for package, name, _, decl in classes:
        if isinstance(decl, T.ClassDeclaration) and decl.extends is not None:
            parent[name] = decl.extends.name.split(".")[-1]

    def dit(name, decl):
        if not isinstance(decl, T.ClassDeclaration):
            return 1
        depth, seen, current = 1, set(), name
        while current in parent and current not in seen:
            seen.add(current)
            depth += 1
            sup = parent[current]
            if sup not in ours:
                return depth  # superclass outside our code
            current = ours[sup][0]
        return depth

    rows = []
    for package, name, file, decl in classes:
        methods = [m for m in members(decl) if isinstance(m, (T.MethodDeclaration, T.ConstructorDeclaration))]
        fields = set()
        for m in members(decl):
            if isinstance(m, T.FieldDeclaration) and "static" not in m.modifiers:
                fields.update(d.name for d in m.declarators)
        # Methods without a body (abstract or in an interface) have nothing to measure.
        wmc = sum(complexity(m) for m in methods if m.body is not None)
        own = {decl.name} | {m.name for m in members(decl) if isinstance(m, TYPES)}
        used = type_names(decl) - own
        cbo = len([n for n in used if n in ours])
        calls = set()
        for n in walk(decl):
            if isinstance(n, T.MethodInvocation):
                calls.add((n.qualifier or "", n.member))
        rfc = len(methods) + len(calls)
        instance = [m for m in methods if isinstance(m, T.MethodDeclaration) and "static" not in m.modifiers]
        uses = [fields_used(m, fields) for m in instance]
        p = q = 0
        for a, b in combinations(uses, 2):
            if a & b:
                q += 1
            else:
                p += 1
        lcom = max(p - q, 0)
        noc = sum(1 for child, sup in parent.items() if sup == decl.name)
        rows.append({
            "class": f"{package}.{name}" if package else name,
            "file": file,
            "methods": len(methods),
            "WMC": wmc,
            "DIT": dit(name, decl),
            "NOC": noc,
            "CBO": cbo,
            "RFC": rfc,
            "LCOM": lcom,
        })
    return rows


if __name__ == "__main__":
    rows = measure(sys.argv[1] if len(sys.argv) > 1 else "src")
    out = open(sys.argv[2], "w", newline="", encoding="utf-8") if len(sys.argv) > 2 else sys.stdout
    writer = csv.DictWriter(out, fieldnames=list(rows[0].keys()), lineterminator="\n")
    writer.writeheader()
    writer.writerows(rows)
    if out is not sys.stdout:
        out.close()
        print(f"Wrote {len(rows)} classes to {sys.argv[2]}")
