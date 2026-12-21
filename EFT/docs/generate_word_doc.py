#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Generador de Documentación Word Editable (.docx) - Evaluación Final Transversal (EFT)
Asignatura: Desarrollo Cloud Native (CDY2204) - Duoc UC
Documenta: IDaaS (Azure AD B2C Frontend & Backend), API Manager (AWS API Gateway),
Colas RabbitMQ en Docker (BFF Producir/Consumir), Oracle Cloud, Amazon S3,
Pipeline CI/CD GitHub Actions y Pruebas Automatizadas.
"""

import os
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import parse_xml
from docx.oxml.ns import nsdecls

def set_bg(cell, fill_hex):
    tcPr = cell._tc.get_or_add_tcPr()
    tcPr.append(parse_xml(f'<w:shd {nsdecls("w")} w:fill="{fill_hex}"/>'))

def set_margins(cell, top=90, bottom=90, left=130, right=130):
    tcPr = cell._tc.get_or_add_tcPr()
    tcPr.append(parse_xml(
        f'<w:tcMar {nsdecls("w")}><w:top w:w="{top}" w:type="dxa"/>'
        f'<w:bottom w:w="{bottom}" w:type="dxa"/><w:left w:w="{left}" w:type="dxa"/>'
        f'<w:right w:w="{right}" w:type="dxa"/></w:tcMar>'
    ))

def heading(doc, text, level):
    h = doc.add_heading(text, level=level)
    h.paragraph_format.space_before = Pt(12)
    h.paragraph_format.space_after = Pt(5)
    r = h.runs[0]
    r.font.bold = True
    if level == 1:
        r.font.size = Pt(16)
        r.font.color.rgb = RGBColor(0, 51, 102)
    elif level == 2:
        r.font.size = Pt(13)
        r.font.color.rgb = RGBColor(0, 102, 153)
    else:
        r.font.size = Pt(11)
        r.font.color.rgb = RGBColor(50, 50, 50)
    return h

def code_block(doc, text):
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    c = tbl.cell(0, 0)
    c.width = Inches(6.5)
    set_bg(c, "F4F6F8")
    set_margins(c, top=100, bottom=100, left=140, right=140)
    r = c.paragraphs[0].add_run(text)
    r.font.name = "Consolas"
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor(30, 41, 59)
    doc.add_paragraph()

def add_table(doc, widths, headers, rows):
    tbl = doc.add_table(rows=1, cols=len(headers))
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, h in enumerate(headers):
        c = tbl.rows[0].cells[i]
        c.text = h
        set_bg(c, "003366")
        set_margins(c)
        p = c.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        for r in p.runs:
            r.font.bold = True
            r.font.size = Pt(9.5)
            r.font.color.rgb = RGBColor(255, 255, 255)
    for idx, row_data in enumerate(rows):
        cells = tbl.add_row().cells
        bg = "F8FAFC" if idx % 2 else "FFFFFF"
        for j, val in enumerate(row_data):
            cells[j].text = str(val)
            set_bg(cells[j], bg)
            set_margins(cells[j], top=70, bottom=70, left=100, right=100)
            for r in cells[j].paragraphs[0].runs:
                r.font.size = Pt(8.8)
    for row in tbl.rows:
        for idx, w in enumerate(widths):
            row.cells[idx].width = Inches(w)
    doc.add_paragraph()

def build():
    doc = Document()
    for s in doc.sections:
        s.top_margin = Inches(0.9)
        s.bottom_margin = Inches(0.9)
        s.left_margin = Inches(0.9)
        s.right_margin = Inches(0.9)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run("DUOC UC - ESCUELA DE INFORMÁTICA Y TELECOMUNICACIONES\nDESARROLLO CLOUD NATIVE (CDY2204)")
    r.bold = True
    r.font.size = Pt(11)
    r.font.color.rgb = RGBColor(90, 90, 90)

    doc.add_paragraph()
    pt = doc.add_paragraph()
    pt.alignment = WD_ALIGN_PARAGRAPH.CENTER
    rt = pt.add_run("DOCUMENTACIÓN OFICIAL Y EVIDENCIAS\nEVALUACIÓN FINAL TRANSVERSAL (EFT - SEMANA 9)")
    rt.bold = True
    rt.font.size = Pt(19)
    rt.font.color.rgb = RGBColor(0, 51, 102)

    ps = doc.add_paragraph()
    ps.alignment = WD_ALIGN_PARAGRAPH.CENTER
    rs = ps.add_run("Plataforma Cloud Native de Venta de Entradas: BFF Orquestador, Microservicios Spring Boot, RabbitMQ, IDaaS Azure AD B2C, API Manager, Oracle Cloud, S3 y CI/CD")
    rs.italic = True
    rs.font.size = Pt(11)
    rs.font.color.rgb = RGBColor(0, 102, 153)

    doc.add_paragraph()
    add_table(doc, [2.1, 4.5], ["Campo", "Detalle"], [
        ["Asignatura", "Desarrollo Cloud Native (CDY2204) - Duoc UC"],
        ["Integrantes", "Víctor Venegas Lind & Compañero/a de Trabajo"],
        ["Repositorio GitHub", "https://github.com/vivenegasl/Desarrollo-Cloud-Native.git (Carpeta: EFT/)"],
        ["Microservicios", "ticket-bff (:8081) + ticket-service (:8080) + Frontend SPA (:80/:443) en EC2 (54.163.222.236)"],
        ["API Gateway (Invoke URL)", "https://pefyiqfs34.execute-api.us-east-1.amazonaws.com"],
        ["IDaaS (Frontend & Backend)", "Azure AD B2C (victorlindzay.b2clogin.com) con MSAL.js y Spring Security"],
        ["Mensajería y Datos", "RabbitMQ en Docker (eft.orders.queue + DLQ) + Oracle Cloud + AWS S3"],
        ["CI/CD Pipeline", ".github/workflows/eft-ci-cd.yml (Maven + Docker Hub + Deploy SSH EC2)"]
    ])

    doc.add_page_break()

    heading(doc, "1. Solución al Caso de Estudio (Plataforma de Venta de Entradas)", 1)
    doc.add_paragraph(
        "La solución implementa una arquitectura distribuida Cloud Native compuesta por:\n"
        "• Frontend Web SPA (Nginx): Autentica usuarios mediante Azure AD B2C (MSAL.js PKCE), lista y agrega eventos (nombre, fecha y precio), "
        "permite seleccionar cantidad de entradas, muestra el resumen en vivo (evento, cantidad, precio unitario y total) y envía la compra al BFF.\n"
        "• Microservicio BFF (ticket-bff, puerto 8081): Valida tokens JWT, calcula el resumen de compra (/api/bff/events/{code}/summary) y "
        "orquesta las colas RabbitMQ mediante dos endpoints dedicados: POST /api/bff/queues/produce y POST /api/bff/queues/consume.\n"
        "• Microservicio Backend Core (ticket-service, puerto 8080): Gestiona eventos, procesa órdenes (/api/v1/orders/process), genera tickets "
        "PDF con código QR y los sube a Amazon S3, persistiendo los registros en Oracle Cloud Autonomous Database."
    )

    heading(doc, "2. Paso a Paso: Configuración de Identity as a Service (Azure AD B2C)", 1)
    doc.add_paragraph(
        "1. En el tenant Azure AD B2C (victorlindzay.onmicrosoft.com, Tenant ID: 1574b27f-a994-4597-80cc-40e9369e1921), acceda a la aplicación "
        "TicketFlow-Securitized-App (Client ID: 59dbb82f-4bd4-4230-a236-7613abcfdd45).\n"
        "2. En 'Authentication' -> Agregue plataforma 'Single-page application (SPA)' con Redirect URIs https://<IP_EC2> y http://localhost, habilitando Access tokens e ID tokens.\n"
        "3. En el User Flow B2C_1_susi -> 'Application claims', marque 'Job Title' (y/o atributo personalizado 'Role') para emitir el rol dentro del JWT.\n"
        "4. En 'Users', asigne a sus usuarios el rol 'ADMIN' o 'USER' en Job Title. Tanto ticket-bff como ticket-service validan las firmas RSA mediante el JWKS endpoint oficial de B2C y aplican RBAC:\n"
        "   • ROLE_ADMIN: puede agregar eventos (POST /api/bff/events y /api/v1/events), eliminar tickets y consultar estadísticas.\n"
        "   • ROLE_USER: puede consultar eventos, calcular resúmenes de compra, producir/consumir colas de compra y descargar sus tickets."
    )

    heading(doc, "3. Paso a Paso: Configuración de API Manager (AWS API Gateway)", 1)
    doc.add_paragraph(
        "1. En AWS Academy -> API Gateway -> HTTP API -> Importar archivo EFT/aws-api-gateway/api-gateway-openapi.json.\n"
        "2. Invoke URL pública desplegada: https://pefyiqfs34.execute-api.us-east-1.amazonaws.com\n"
        "3. Se registran todas las rutas del sistema bajo un único punto de entrada HTTPS:\n"
        "   • ANY /api/bff/{proxy+} → Integración HTTP Proxy hacia ticket-bff (http://54.163.222.236:8081/api/bff/{proxy}).\n"
        "   • ANY /api/v1/{proxy+} → Integración HTTP Proxy hacia ticket-service (http://54.163.222.236:8080/api/v1/{proxy}).\n"
        "   • GET /actuator/health → Ruta pública de monitoreo.\n"
        "4. Todas las rutas /api/** están protegidas con el autorizador JWT (AzureB2CAuthorizer) configurado con Issuer "
        "https://victorlindzay.b2clogin.com/tfp/1574b27f-a994-4597-80cc-40e9369e1921/b2c_1_susi/v2.0/ y Audience 59dbb82f-4bd4-4230-a236-7613abcfdd45."
    )

    heading(doc, "4. Paso a Paso: Colas RabbitMQ en Docker y Orquestación BFF", 1)
    doc.add_paragraph(
        "El servicio RabbitMQ se despliega en contenedor Docker (rabbitmq:3-management-alpine) mediante EFT/docker-compose.yml:\n"
        "• Cola Principal (eft.orders.queue): Recibe las órdenes producidas desde el BFF.\n"
        "• Cola de Errores DLQ (eft.orders.error.queue): Almacena órdenes fallidas vía Dead Letter Exchange (eft.orders.dlx).\n"
        "• Endpoint 1 (Producir): POST /api/bff/queues/produce → Encola la orden de compra con el resumen calculado.\n"
        "• Endpoint 2 (Consumir): POST /api/bff/queues/consume → Lee los mensajes de RabbitMQ y llama a /api/v1/orders/process en el Backend "
        "para persistir en Oracle Cloud y generar los tickets PDF en Amazon S3."
    )

    heading(doc, "5. Base de Datos Oracle Cloud, Amazon S3 y Pipeline CI/CD", 1)
    doc.add_paragraph(
        "• Scripts Oracle Cloud: Incluidos en EFT/oracle/schema_eft.sql (tablas EVENTS, EFT_PURCHASE_ORDERS, TICKETS, TICKET_HISTORY y TICKET_QUEUE_CONSUMED_S3).\n"
        "• Almacenamiento Cloud (S3): Generación y subida automática de PDFs con código QR al bucket ticketflow-storage-duoc-vjvl.\n"
        "• Pipeline CI/CD: Definido en .github/workflows/eft-ci-cd.yml con 3 etapas: Maven Build & Tests (ticket-service + ticket-bff), "
        "Docker Hub Build & Push (3 imágenes) y despliegue automático vía SSH en AWS EC2."
    )

    heading(doc, "6. Evidencias de Pruebas Automatizadas y Postman (PKCE + 409 Conflict)", 1)
    add_table(doc, [1.6, 2.3, 1.5, 1.2], ["Servicio", "Prueba Ejecutada", "Validación", "Resultado"], [
        ["ticket-service", "Contexto EFT + Oracle Driver + S3", "Carga de beans y repositorios", "PASS"],
        ["ticket-service", "Seguridad JWT (401 sin token)", "Bloqueo perimetral Spring Security", "PASS (401)"],
        ["ticket-service", "RBAC cliente/USER vs ADMIN", "USER/cliente recibe 403 al crear; ADMIN recibe 201", "PASS (403/201)"],
        ["ticket-service", "Control de Cupos + Idempotencia", "Orden con quantity > cupos responde 409 Conflict", "PASS (409)"],
        ["ticket-bff", "Seguridad JWT en BFF", "GET /api/bff/events sin token retorna 401", "PASS (401)"],
        ["ticket-bff", "RBAC en BFF al crear eventos", "ROLE_USER bloqueado con 403 Forbidden", "PASS (403)"],
        ["ticket-bff", "Endpoint 1: Producir a RabbitMQ", "POST /api/bff/queues/produce calcula 3x25000=75000 y encola", "PASS (202)"],
        ["ticket-bff", "Endpoint 2: Consumir de RabbitMQ", "POST /api/bff/queues/consume lee eft.orders.queue", "PASS (200)"]
    ])

    code_block(doc,
        "// Evidencia Resumen de Compra en BFF: GET /api/bff/events/evento123/summary?quantity=3\n"
        "{\n"
        "  \"eventCode\": \"evento123\", \"eventName\": \"Cloud Native Summit Santiago 2026\",\n"
        "  \"quantity\": 3, \"unitPrice\": 25000.00, \"totalPrice\": 75000.00, \"currency\": \"CLP\"\n"
        "}\n\n"
        "// Evidencia Producir Orden en Cola RabbitMQ: POST /api/bff/queues/produce\n"
        "{\n"
        "  \"status\": \"ENQUEUED\", \"queue\": \"eft.orders.queue\",\n"
        "  \"orderCode\": \"ORD-AA8F6D\", \"quantity\": 3, \"totalAmount\": 75000.00\n"
        "}"
    )

    doc.add_paragraph(
        "[Espacio editable para insertar capturas de pantalla en vivo de: Frontend SPA autenticado con Azure AD B2C, "
        "RabbitMQ Management UI, AWS API Gateway, Oracle Cloud SQL Worksheet, Amazon S3 y Pipeline CI/CD en GitHub Actions]"
    )

    out = os.path.abspath(os.path.join(os.path.dirname(__file__), "DOCUMENTACION_EFT_CLOUD_NATIVE.docx"))
    doc.save(out)
    print(f"Word EFT generado: {out}")

if __name__ == "__main__":
    build()
