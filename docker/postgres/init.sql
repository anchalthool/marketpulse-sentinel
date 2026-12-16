--
-- PostgreSQL database dump
--

\restrict vE3mxSklywSdeeFQzEL7pheIOEgaGmufiIY3KhY6HTYcFIl0VtPhO0AdT7iyI2C

-- Dumped from database version 17.11 (Homebrew)
-- Dumped by pg_dump version 17.12 (Homebrew)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: incident_events; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.incident_events (
    incident_id uuid NOT NULL,
    sequence_number bigint NOT NULL,
    exchange character varying(20) NOT NULL,
    symbol character varying(20) NOT NULL,
    trade_id text NOT NULL,
    price numeric NOT NULL,
    quantity numeric NOT NULL,
    event_time timestamp with time zone NOT NULL,
    received_time timestamp with time zone NOT NULL,
    recorded_at timestamp with time zone NOT NULL,
    CONSTRAINT valid_incident_price CHECK ((price > (0)::numeric)),
    CONSTRAINT valid_incident_quantity CHECK ((quantity > (0)::numeric)),
    CONSTRAINT valid_sequence CHECK ((sequence_number >= 0))
);


--
-- Name: market_incidents; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.market_incidents (
    incident_id uuid NOT NULL,
    symbol character varying(20) NOT NULL,
    anomaly_id uuid NOT NULL,
    anomaly_type character varying(50) NOT NULL,
    severity character varying(20) NOT NULL,
    detected_at timestamp with time zone NOT NULL,
    description text NOT NULL,
    metadata jsonb DEFAULT '{}'::jsonb NOT NULL,
    status character varying(20) NOT NULL,
    capture_start timestamp with time zone NOT NULL,
    capture_end timestamp with time zone NOT NULL,
    event_count integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT valid_capture_window CHECK ((capture_end >= capture_start)),
    CONSTRAINT valid_event_count CHECK ((event_count >= 0)),
    CONSTRAINT valid_incident_severity CHECK (((severity)::text = ANY ((ARRAY['INFO'::character varying, 'WARNING'::character varying, 'CRITICAL'::character varying])::text[]))),
    CONSTRAINT valid_incident_status CHECK (((status)::text = ANY ((ARRAY['RECORDING'::character varying, 'COMPLETED'::character varying, 'FAILED'::character varying])::text[])))
);


--
-- Name: market_trades; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.market_trades (
    id bigint NOT NULL,
    trade_id text NOT NULL,
    symbol character varying(20) NOT NULL,
    exchange character varying(20) NOT NULL,
    price numeric NOT NULL,
    quantity numeric NOT NULL,
    event_time timestamp with time zone NOT NULL,
    received_time timestamp with time zone NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    trade_date date GENERATED ALWAYS AS (((event_time AT TIME ZONE 'America/New_York'::text))::date) STORED,
    CONSTRAINT market_trades_price_check CHECK ((price > (0)::numeric)),
    CONSTRAINT market_trades_quantity_check CHECK ((quantity > (0)::numeric))
);


--
-- Name: market_trades_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.market_trades ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.market_trades_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: incident_events incident_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incident_events
    ADD CONSTRAINT incident_events_pkey PRIMARY KEY (incident_id, sequence_number);


--
-- Name: market_incidents market_incidents_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.market_incidents
    ADD CONSTRAINT market_incidents_pkey PRIMARY KEY (incident_id);


--
-- Name: market_trades market_trades_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.market_trades
    ADD CONSTRAINT market_trades_pkey PRIMARY KEY (id);


--
-- Name: market_trades unique_market_trade; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.market_trades
    ADD CONSTRAINT unique_market_trade UNIQUE (trade_date, exchange, symbol, trade_id);


--
-- Name: idx_incidents_detected_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incidents_detected_at ON public.market_incidents USING btree (detected_at DESC);


--
-- Name: idx_incidents_symbol_detected_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incidents_symbol_detected_at ON public.market_incidents USING btree (symbol, detected_at DESC);


--
-- Name: idx_incidents_type_detected_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_incidents_type_detected_at ON public.market_incidents USING btree (anomaly_type, detected_at DESC);


--
-- Name: idx_trades_event_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_trades_event_time ON public.market_trades USING btree (event_time);


--
-- Name: idx_trades_symbol_event_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_trades_symbol_event_time ON public.market_trades USING btree (symbol, event_time DESC);


--
-- Name: incident_events fk_market_incident; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.incident_events
    ADD CONSTRAINT fk_market_incident FOREIGN KEY (incident_id) REFERENCES public.market_incidents(incident_id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict vE3mxSklywSdeeFQzEL7pheIOEgaGmufiIY3KhY6HTYcFIl0VtPhO0AdT7iyI2C

